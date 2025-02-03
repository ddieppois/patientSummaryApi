package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.generators;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.ContactRelationshipEnum;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.FhirGenderIdentityEnum;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.LanguageEnum;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.PatientDemographicData;
import org.hl7.fhir.r4.model.*;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;

import static com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.BundleUtils.*;

@Service
public class PatientBundleGenerator extends AbstractBundleGenerator implements BundleGenerator {

    @Override
    public List<Bundle.BundleEntryComponent> processBundleResource(PatientSummaryResponse patientSummaryResponse) {
        PatientDemographicData demographicData = patientSummaryResponse.getPatientDemographicData();
        if (demographicData == null) {
            return List.of();
        }

        // Initialize Patient resource
        Patient patient = new Patient();
        patient.setId(demographicData.getPatientId());

        // Set meta profile
        patient.getMeta().addProfile(PATIENT_PROFILE_URL);

        // Add gender identity extension
        updatePatientGenderIdentity(patient, demographicData);

        // Add interpreter needed extension
        if (demographicData.isInterpreterNeeded()) {
            patient.addExtension(new Extension()
                    .setUrl(PATIENT_INTERPRETER_NEEDED_EXTENSION_URL)
                    .setValue(new BooleanType(demographicData.isInterpreterNeeded())));
        }

        // Set identifier for health number
        if (demographicData.getHealthNumber() != null) {
            patient.addIdentifier(new Identifier()
                    .setSystem(PATIENT_IDENTIFIER_SYSTEM)
                    .setValue(demographicData.getHealthNumber())
                    .setType(new CodeableConcept()
                            .addCoding(new Coding()
                                    .setSystem(SYSTEM_V2_0203)
                                    .setCode("JHN"))));
        }

        patient.setActive(true);

        // Set name
        patient.addName()
                .setFamily(demographicData.getLastName())
                .addGiven(demographicData.getFirstName())
                .setUse(HumanName.NameUse.OFFICIAL)
                .setText(demographicData.getFirstName() + " " + demographicData.getLastName());

        // Set nickname
        if (demographicData.getNameUsed() != null) {
            patient.addName()
                    .addGiven(demographicData.getNameUsed())
                    .setUse(HumanName.NameUse.NICKNAME);
        }

        // Set gender
        if (demographicData.getGender() != null) {
            patient.setGender(Enumerations.AdministrativeGender.fromCode(demographicData.getGender().toLowerCase()));
        }

        // Set birthdate
        if (demographicData.getDob() != null) {
            LocalDate dob = demographicData.getDob();
            Date birthDate = Date.from(dob.atStartOfDay(ZoneId.systemDefault()).toInstant());
            patient.setBirthDate(birthDate);
        }

        // Set telecom details
        updateTelecom(patient, demographicData);

        // Set address
        if (demographicData.getAddressLine() != null) {
            Address address = new Address();
            address.addLine(demographicData.getAddressLine())
                    .setCity(demographicData.getCity())
                    .setState(demographicData.getState())
                    .setPostalCode(demographicData.getPostalCode())
                    .setCountry(demographicData.getCountry());
            patient.addAddress(address);
        }

        // Add preferred language as communication
        if (demographicData.getPreferredLanguage() != null && LanguageEnum.fromString(demographicData.getPreferredLanguage()) != null) {
            LanguageEnum language = LanguageEnum.fromString(demographicData.getPreferredLanguage());
            patient.addCommunication()
                    .setLanguage(new CodeableConcept()
                            .addCoding(new Coding()
                                    .setSystem("urn:ietf:bcp:47#" + language.getCode())
                                    .setCode(language.getCode())
                                    .setDisplay(language.getDisplay()))
                    )
                    .setPreferred(true);
        }

        // Add contact
        addContact(patient, demographicData);

        // Create patient entry for the bundle
        Bundle.BundleEntryComponent patientEntry = new Bundle.BundleEntryComponent()
                .setResource(patient)
                .setFullUrl(FULL_URL_BASE + "/Patient/" + demographicData.getPatientId());

        return List.of(patientEntry);
    }

    private void updatePatientGenderIdentity(Patient patient, PatientDemographicData demographicData) {
        if (demographicData.getGenderIdentity() != null) {
            Extension genderIdentityExtension = new Extension()
                    .setUrl(PATIENT_RECORDED_GENDER_EXTENSION_URL);

            FhirGenderIdentityEnum genderIdentity = FhirGenderIdentityEnum.fromString(demographicData.getGenderIdentity());

            Extension valueExtension = new Extension()
                    .setUrl("value")
                    .setValue(new CodeableConcept()
                            .addCoding(new Coding()
                                    .setCode(genderIdentity.getCode())
                                    .setDisplay(genderIdentity.getDisplay())));

            genderIdentityExtension.addExtension(valueExtension);

            patient.addExtension(genderIdentityExtension);

        }
    }

    private void updateTelecom(Patient patient, PatientDemographicData demographicData) {
        // Add home phone
        if (demographicData.getHomePhone() != null && !demographicData.getHomePhone().isEmpty()) {
            patient.addTelecom()
                    .setSystem(ContactPoint.ContactPointSystem.PHONE)
                    .setValue(demographicData.getHomePhone())
                    .setUse(ContactPoint.ContactPointUse.HOME)
                    .setRank(DEFAULT_HOME_PHONE_RANK);
        }

        // Add cell phone
        if (demographicData.getCellPhone() != null && !demographicData.getCellPhone().isEmpty()) {
            patient.addTelecom()
                    .setSystem(ContactPoint.ContactPointSystem.PHONE)
                    .setValue(demographicData.getCellPhone())
                    .setUse(ContactPoint.ContactPointUse.MOBILE)
                    .setRank(DEFAULT_MOBILE_PHONE_RANK);
        }

        // Add email
        if (demographicData.getEmail() != null && !demographicData.getEmail().isEmpty()) {
            patient.addTelecom()
                    .setSystem(ContactPoint.ContactPointSystem.EMAIL)
                    .setValue(demographicData.getEmail())
                    .setUse(ContactPoint.ContactPointUse.HOME);
        }
    }

    private void addContact(Patient patient, PatientDemographicData demographicData) {
        if (demographicData.getFamilyContact() != null && demographicData.getRelationship() != null && demographicData.getFamilyPhone() != null) {
            Patient.ContactComponent contact = new Patient.ContactComponent();

            ContactRelationshipEnum relationshipEnum = ContactRelationshipEnum.fromCode(demographicData.getRelationship());
            if (relationshipEnum != null) {
                contact.addRelationship()
                        .addCoding(new Coding()
                                .setSystem(PATIENT_CONTACT_RELATIONSHIP_SYSTEM)
                                .setCode(relationshipEnum.getCode())
                                .setDisplay(relationshipEnum.getDisplay()));
            }

            String[] nameParts = demographicData.getFamilyContact().split(" ", 2);
            HumanName contactName = new HumanName().setUse(HumanName.NameUse.OFFICIAL);
            if (nameParts.length > 1) {
                contactName.setFamily(nameParts[1]).addGiven(nameParts[0]);
            } else {
                contactName.addGiven(nameParts[0]);
            }
            contact.setName(contactName);

            contact.addTelecom(new ContactPoint()
                    .setSystem(ContactPoint.ContactPointSystem.PHONE)
                    .setValue(demographicData.getFamilyPhone())
                    .setUse(ContactPoint.ContactPointUse.MOBILE));

            patient.addContact(contact);
        }
    }
}
