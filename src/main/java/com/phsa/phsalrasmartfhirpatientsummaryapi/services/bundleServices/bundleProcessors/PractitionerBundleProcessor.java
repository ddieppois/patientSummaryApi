package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.bundleProcessors;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.PractitionerData;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.ValueSetData;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.EmrResourcesRequestService;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.ContactPoint;
import org.hl7.fhir.r4.model.Identifier;
import org.hl7.fhir.r4.model.Practitioner;
import org.hl7.fhir.r4.model.Practitioner.PractitionerQualificationComponent;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.HumanName;
import org.hl7.fhir.r4.model.Address;
import org.springframework.stereotype.Service;

import java.util.List;

import static com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.BundleUtils.*;

@Service
public class PractitionerBundleProcessor extends AbstractBundleProcessor implements BundleProcessors {

    public PractitionerBundleProcessor(EmrResourcesRequestService emrResourcesRequestService) {
        super(emrResourcesRequestService);
    }

    @Override
    public List<Bundle.BundleEntryComponent> processBundleResource(PatientSummaryResponse patientSummaryResponse, String authorizationHeader) {
        PractitionerData practitionerData = patientSummaryResponse.getPractitionerData();
        if (practitionerData == null) {
            return List.of();
        }

        // Create Practitioner resource
        Practitioner practitioner = new Practitioner();
        practitioner.setId(practitionerData.getPractitionerId());

        // Set meta profile
        practitioner.getMeta().addProfile(PRACTITIONER_PROFILE_URL);

        // Add identifier (example system used, replace as needed)
        if (practitionerData.getMsp() != null) {
            practitioner.addIdentifier(new Identifier()
                    .setSystem(PRACTITIONER_IDENTIFIER_SYSTEM)
                    .setValue(practitionerData.getMsp()));
        }

        // Set name
        HumanName name = new HumanName()
                .setUse(HumanName.NameUse.OFFICIAL)
                .setFamily(practitionerData.getLastName())
                .addGiven(practitionerData.getFirstName());

        practitioner.addName(name);

        // Set telecom details
        setPractitionerTelecom(practitioner, practitionerData);

        // Set qualification
        if (practitionerData.getQualification() != null) {
            ValueSetData practitionerDataQualification = practitionerData.getQualification();
            PractitionerQualificationComponent qualification = new PractitionerQualificationComponent();
            qualification.setCode(new CodeableConcept()
                    .addCoding(new Coding()
                            .setSystem(practitionerDataQualification.getSystem())
                            .setCode(practitionerDataQualification.getCode())
                            .setDisplay(practitionerDataQualification.getDisplay())));
            practitioner.addQualification(qualification);
        }

        // Add address
        if (practitionerData.getAddressLine() != null) {
            Address address = new Address()
                    .addLine(practitionerData.getAddressLine())
                    .setCity(practitionerData.getCity())
                    .setState(practitionerData.getState())
                    .setPostalCode(practitionerData.getPostalCode())
                    .setCountry(practitionerData.getCountry());
            practitioner.addAddress(address);
        }

        // Create practitioner bundle entry
        Bundle.BundleEntryComponent practitionerEntry = new Bundle.BundleEntryComponent()
                .setResource(practitioner)
                .setFullUrl(FULL_URL_BASE + "Practitioner/" + practitionerData.getPractitionerId());

        return List.of(practitionerEntry);
    }

    private void setPractitionerTelecom(Practitioner practitioner, PractitionerData practitionerData) {
        // Add primary phone (work, rank 1)
        if (practitionerData.getPhone() != null) {
            practitioner.addTelecom(new ContactPoint()
                    .setSystem(ContactPoint.ContactPointSystem.PHONE)
                    .setValue(practitionerData.getPhone())
                    .setUse(ContactPoint.ContactPointUse.WORK)
                    .setRank(1));
        }

        // Add alternate phone (mobile, rank 2)
        if (practitionerData.getAlternatePhone() != null) {
            practitioner.addTelecom(new ContactPoint()
                    .setSystem(ContactPoint.ContactPointSystem.PHONE)
                    .setValue(practitionerData.getAlternatePhone())
                    .setUse(ContactPoint.ContactPointUse.MOBILE)
                    .setRank(2));
        }

        // Add fax (work)
        if (practitionerData.getFax() != null) {
            practitioner.addTelecom(new ContactPoint()
                    .setSystem(ContactPoint.ContactPointSystem.FAX)
                    .setValue(practitionerData.getFax())
                    .setUse(ContactPoint.ContactPointUse.WORK));
        }
    }
}
