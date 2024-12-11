package com.phsa.phsalrasmartfhirpatientsummaryapi.services.fhir.bundleServices.fhirBundleProcessor;

import com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.bundleProcessors.AbstractBundleProcessor;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.EmrResourcesRequestService;
import lombok.Getter;
import lombok.Setter;
import org.apache.commons.lang3.StringUtils;
import org.hl7.fhir.r4.model.*;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class FhirPatientBundleProcessor extends AbstractBundleProcessor implements FhirBundleProcessors {

    private final EmrResourcesRequestService emrResourcesRequestService;

    @Getter
    @Setter
    private String practitionerId;

    public FhirPatientBundleProcessor(EmrResourcesRequestService emrResourcesRequestService) {
        super(emrResourcesRequestService);
        this.emrResourcesRequestService = emrResourcesRequestService;
    }

    @Override
    public List<Bundle.BundleEntryComponent> processBundleResource(String resourceId) {
        Patient patient = emrResourcesRequestService.getPatientResource(resourceId, null);

        if (patient == null) {
            return List.of();
        }

        extractPractitionerId(patient);

        Bundle.BundleEntryComponent patientEntry = createPatientBundleEntry(patient);
        return List.of(patientEntry);
    }

    private void extractPractitionerId(Patient patient) {
        Optional<String> practitionerReference = patient.getGeneralPractitioner().stream()
                .map(Reference::getReference)
                .filter(ref -> ref.startsWith("Practitioner/"))
                .map(ref -> ref.split("/")[1]) // Extract the ID part from the reference
                .findFirst();

        practitionerReference.ifPresent(this::setPractitionerId);
    }

    private Bundle.BundleEntryComponent createPatientBundleEntry(Patient patient) {
        // Add meta profile
        patient.getMeta().addProfile("http://fhir.infoway-inforoute.ca/io/psca/StructureDefinition/patient-ca-ps");

        // Extract data from the Patient object and set additional fields
        extractExtensions(patient);
        processIdentifiers(patient);
        processNames(patient);
        processTelecoms(patient);
        processAddresses(patient);
        processCommunication(patient);
        processContacts(patient);

        // Create and return the bundle entry
        return new Bundle.BundleEntryComponent()
                .setResource(patient)
                .setFullUrl("urn:uuid:" + patient.getId());
    }

    private void extractExtensions(Patient patient) {
        // Collect relevant extensions to avoid modifying during iteration
        List<Extension> relevantExtensions = patient.getExtension().stream()
                .filter(ext -> ext.getUrl().equals("http://hl7.org/fhir/StructureDefinition/individual-recordedSexOrGender")
                        || ext.getUrl().equals("http://hl7.org/fhir/StructureDefinition/patient-interpreterRequired"))
                .toList();

        // Add collected extensions
        relevantExtensions.forEach(patient::addExtension);
    }

    private void processIdentifiers(Patient patient) {
        // Collect and add identifiers if available
        if (patient.hasIdentifier()) {
            List<Identifier> identifiers = patient.getIdentifier().stream()
                    .map(identifier -> new Identifier()
                            .setSystem(identifier.getSystem())
                            .setValue(identifier.getValue()))
                    .toList();
            patient.getIdentifier().clear();
            patient.getIdentifier().addAll(identifiers);
        }
    }

    private void processNames(Patient patient) {
        if (patient.hasName()) {
            List<HumanName> names = patient.getName().stream()
                    .map(name -> new HumanName()
                            .setUse(name.getUse())
                            .setFamily(name.getFamily())
                            .addGiven(StringUtils.join(name.getGiven(), " ")))
                    .toList();
            patient.getName().clear();
            patient.getName().addAll(names);
        }
    }

    private void processTelecoms(Patient patient) {
        if (patient.hasTelecom()) {
            List<ContactPoint> telecoms = patient.getTelecom().stream()
                    .map(telecom -> new ContactPoint()
                            .setSystem(telecom.getSystem())
                            .setValue(telecom.getValue())
                            .setUse(telecom.getUse())
                            .setRank(telecom.getRank()))
                    .toList();
            patient.getTelecom().clear();
            patient.getTelecom().addAll(telecoms);
        }
    }

    private void processAddresses(Patient patient) {
        // Collect and add addresses if available
        if (patient.hasAddress()) {
            List<Address> addresses = patient.getAddress().stream()
                    .map(address -> new Address()
                            .setLine(address.getLine())
                            .setCity(address.getCity())
                            .setState(address.getState())
                            .setPostalCode(address.getPostalCode())
                            .setCountry(address.getCountry()))
                    .toList();
            patient.getAddress().clear();
            patient.getAddress().addAll(addresses);
        }
    }

    private void processCommunication(Patient patient) {
        // Collect and add communication preferences if available
        if (patient.hasCommunication()) {
            List<Patient.PatientCommunicationComponent> communications = patient.getCommunication().stream()
                    .map(communication -> new Patient.PatientCommunicationComponent()
                            .setLanguage(communication.getLanguage())
                            .setPreferred(communication.getPreferred()))
                    .toList();
            patient.getCommunication().clear();
            patient.getCommunication().addAll(communications);
        }
    }

    private void processContacts(Patient patient) {
        // Collect and add contacts if available
        if (patient.hasContact()) {
            List<Patient.ContactComponent> contacts = patient.getContact().stream()
                    .map(contact -> {
                        Patient.ContactComponent newContact = new Patient.ContactComponent();
                        if (contact.hasRelationship()) {
                            newContact.setRelationship(contact.getRelationship());
                        }
                        if (contact.hasName()) {
                            newContact.setName(contact.getName());
                        }
                        if (contact.hasTelecom()) {
                            newContact.setTelecom(contact.getTelecom());
                        }
                        return newContact;
                    })
                    .toList();
            patient.getContact().clear();
            patient.getContact().addAll(contacts);
        }
    }
}
