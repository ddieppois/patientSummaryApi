package com.phsa.phsalrasmartfhirpatientsummaryapi.services;

import ca.uhn.fhir.context.FhirContext;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.*;
import org.hl7.fhir.r4.model.*;
import org.springframework.stereotype.Service;

import java.time.ZoneOffset;
import java.util.Collections;
import java.util.Date;
import java.util.List;

@Service
public class BundleGeneratorService {
    public String generateFhirBundle(PatientSummaryResponse response) {
        // Create a new FHIR bundle
        Bundle bundle = createFhirBundle(response);

        // Initialize the FHIR context
        FhirContext ctx = FhirContext.forR4();

        // Encode the bundle to a JSON string
        String bundleJson = ctx.newJsonParser().setPrettyPrint(true).encodeResourceToString(bundle);

        return bundleJson;
    }

    private Bundle createFhirBundle(PatientSummaryResponse response) {
        // Create a new FHIR bundle with specific metadata
        Bundle bundle = new Bundle();
        bundle.setId("Bundle1Example");
        bundle.setType(Bundle.BundleType.DOCUMENT);
        bundle.setTimestamp(new Date());
        bundle.getMeta().addProfile("http://fhir.infoway-inforoute.ca/io/psca/StructureDefinition/bundle-ca-ps");

        // Set identifier
        Identifier identifier = new Identifier();
        identifier.setSystem("urn:oid:2.16.724.4.8.10.200.10");
        identifier.setValue("269efaf3-2dbf-44fe-9561-c9ce27801c6f");
        bundle.setIdentifier(identifier);

        // Add Composition resource
        bundle.addEntry(createCompositionResource(response));

        // Add Patient resource if available
        if (response.getPatientDemographicData() != null) {
            bundle.addEntry(createPatientResource(response.getPatientDemographicData()));
        }

        // Add Practitioner resource if available
        if (response.getPractitionerData() != null) {
            bundle.addEntry(createPractitionerRoleResource(response.getPractitionerData()));
        }

        // Add AllergyIntolerance resources
        List<AllergiesIntoleranceData> allergies = response.getAllergiesIntoleranceData() != null ? response.getAllergiesIntoleranceData() : Collections.emptyList();
        for (AllergiesIntoleranceData allergy : allergies) {
            bundle.addEntry(createAllergyResource(allergy, response.getPatientId()));
        }

        // Add Procedure resources
        List<ProcedureData> procedures = response.getProcedureData() != null ? response.getProcedureData() : Collections.emptyList();
        for (ProcedureData procedure : procedures) {
            bundle.addEntry(createProcedureResource(procedure, response.getPatientId()));
        }

        // Add Immunization resources
        List<ImmunizationData> immunizations = response.getImmunizationData() != null ? response.getImmunizationData() : Collections.emptyList();
        for (ImmunizationData immunization : immunizations) {
            bundle.addEntry(createImmunizationResource(immunization, response.getPatientId()));
        }

        // Add MedicationRequest resource if available
        if (response.getMedicationData() != null) {
            bundle.addEntry(createMedicationResource(response.getMedicationData(), response.getPatientId()));
        }

        // Add Condition (Problem) resources
        List<ProblemData> problems = response.getProblemData() != null ? response.getProblemData() : Collections.emptyList();
        for (ProblemData problem : problems) {
            bundle.addEntry(createConditionResource(problem, response.getPatientId()));
        }

        return bundle;
    }

    private Bundle.BundleEntryComponent createCompositionResource(PatientSummaryResponse response) {
        Composition composition = new Composition();
        composition.setId("Composition1Example");

        // Meta and Profile
        composition.getMeta().addProfile("http://fhir.infoway-inforoute.ca/io/psca/StructureDefinition/composition-ca-ps");

        // Identifier
        composition.setIdentifier(new Identifier()
                .setSystem("http://example.org")
                .setValue("12345678"));

        // Set status
        composition.setStatus(Composition.CompositionStatus.FINAL);

        // Set type
        composition.getType().addCoding()
                .setSystem("http://loinc.org")
                .setCode("60591-5")
                .setDisplay("Patient summary Document");

        // Set subject (Patient)
        composition.setSubject(new Reference("Patient/" + response.getPatientId()));

        // Set author (Practitioner)
        if (response.getPractitionerId() != null) {
            composition.addAuthor(new Reference("PractitionerRole/" + response.getPractitionerId()));
        }

        // Set date
        composition.setDate(new Date());

        // Title
        composition.setTitle("Patient Summary as of " + new Date());

        // Set custodian (Organization)
        composition.setCustodian(new Reference("Organization/organization1-example"));

        return new Bundle.BundleEntryComponent().setResource(composition);
    }

    private Bundle.BundleEntryComponent createPatientResource(PatientDemographicData demographicData) {
        Patient patient = new Patient();
        patient.setId("patient1-example");

        // Set patient name
        patient.addName()
                .setFamily(demographicData.getLastName())
                .addGiven(demographicData.getFirstName());

        // Set patient gender
        patient.setGender(Enumerations.AdministrativeGender.fromCode(demographicData.getGender().toLowerCase()));

        // Set patient birthdate
        patient.setBirthDate(Date.from(demographicData.getDob().atStartOfDay(ZoneOffset.UTC).toInstant()));

        // Set patient identifier
        patient.addIdentifier()
                .setSystem("urn:oid:0.1.2.3.4.5.6.7")
                .setValue(demographicData.getHealthNumber());

        // Set meta profile for patient resource
        patient.getMeta().addProfile("http://fhir.infoway-inforoute.ca/io/psca/StructureDefinition/patient-ca-ps");

        return new Bundle.BundleEntryComponent().setResource(patient);
    }

    private Bundle.BundleEntryComponent createPractitionerRoleResource(PractitionerData practitionerData) {
        PractitionerRole practitionerRole = new PractitionerRole();
        practitionerRole.setId("practitionerrole1-example");

        // Set practitioner reference
        practitionerRole.setPractitioner(new Reference("Practitioner/practitioner1-example"));

        // Set organization
        practitionerRole.setOrganization(new Reference("Organization/organization1-example"));

        // Set code (Role)
        practitionerRole.addCode().addCoding()
                .setSystem("https://fhir.infoway-inforoute.ca/CodeSystem/scptype")
                .setCode("MD")
                .setDisplay("Medical Doctor");

        return new Bundle.BundleEntryComponent().setResource(practitionerRole);
    }

    private Bundle.BundleEntryComponent createAllergyResource(AllergiesIntoleranceData allergyData, String patientId) {
        AllergyIntolerance allergy = new AllergyIntolerance();
        allergy.setId("allergy-example");

        allergy.getClinicalStatus().addCoding()
                .setSystem("http://terminology.hl7.org/CodeSystem/allergyintolerance-clinical")
                .setCode("active");

        allergy.getVerificationStatus().addCoding()
                .setSystem("http://terminology.hl7.org/CodeSystem/allergyintolerance-verification")
                .setCode("confirmed");

        allergy.getCode().addCoding()
                .setSystem("http://snomed.info/sct")
                .setCode("227493005")
                .setDisplay(allergyData.getAllergen());

        allergy.getPatient().setReference("Patient/" + patientId);
        allergy.setOnset(new DateTimeType(allergyData.getDateIdentified().toString()));

        // Set meta profile for allergy resource
        allergy.getMeta().addProfile("http://fhir.infoway-inforoute.ca/io/psca/StructureDefinition/allergyintolerance-ca-ps");

        return new Bundle.BundleEntryComponent().setResource(allergy);
    }

    private Bundle.BundleEntryComponent createConditionResource(ProblemData problemData, String patientId) {
        Condition condition = new Condition();
        condition.setId("condition-example");

        condition.getClinicalStatus().addCoding()
                .setSystem("http://terminology.hl7.org/CodeSystem/condition-clinical")
                .setCode(problemData.isActive() ? "active" : "inactive");

        condition.getCode().addCoding()
                .setSystem("http://snomed.info/sct")
                .setCode("368009")
                .setDisplay(problemData.getProblem());

        condition.getSubject().setReference("Patient/" + patientId);
        condition.setOnset(new DateTimeType(problemData.getOnsetDate().toString()));

        // Set meta profile for condition resource
        condition.getMeta().addProfile("http://fhir.infoway-inforoute.ca/io/psca/StructureDefinition/condition-ca-ps");

        return new Bundle.BundleEntryComponent().setResource(condition);
    }

    private Bundle.BundleEntryComponent createImmunizationResource(ImmunizationData immunizationData, String patientId) {
        Immunization immunization = new Immunization();
        immunization.setId("immunization-example");

        immunization.getVaccineCode().addCoding()
                .setSystem("http://hl7.org/fhir/sid/cvx")
                .setDisplay(immunizationData.getAgent());

        immunization.getPatient().setReference("Patient/" + patientId);
        immunization.setOccurrence(new DateTimeType(immunizationData.getDateAdministered().toString()));

        // Set meta profile for immunization resource
        immunization.getMeta().addProfile("http://hl7.org/fhir/ca/baseline/StructureDefinition/profile-immunization");

        return new Bundle.BundleEntryComponent().setResource(immunization);
    }

    private Bundle.BundleEntryComponent createProcedureResource(ProcedureData procedureData, String patientId) {
        Procedure procedure = new Procedure();
        procedure.setId("procedure-example");

        procedure.getCode().addCoding()
                .setSystem("http://snomed.info/sct")
                .setCode("2345678")
                .setDisplay(procedureData.getProcedure());

        procedure.getSubject().setReference("Patient/" + patientId);
        procedure.setPerformed(new DateTimeType(procedureData.getDatePerformed().toString()));

        // Set meta profile for procedure resource
        procedure.getMeta().addProfile("http://fhir.infoway-inforoute.ca/io/psca/StructureDefinition/procedure-ca-ps");

        return new Bundle.BundleEntryComponent().setResource(procedure);
    }

    private Bundle.BundleEntryComponent createMedicationResource(MedicationData medicationData, String patientId) {
        MedicationRequest medicationRequest = new MedicationRequest();
        medicationRequest.setId("medication-example");

        for (MedicationStatementData medicationStatement : medicationData.getMedicationStatementList()) {
            // Set medication code and details
            medicationRequest.getMedicationCodeableConcept().addCoding()
                    .setSystem("http://www.whocc.no/atc")
                    .setDisplay(medicationStatement.getMedication());

            // Extract numeric part of the dose and handle exceptions
            String doseString = medicationStatement.getDose().replaceAll("[^\\d.]", ""); // Strip non-numeric characters
            double doseValue = 0.0;
            try {
                doseValue = Double.parseDouble(doseString);
            } catch (NumberFormatException e) {
                // Handle the case where dose can't be parsed as a number (log, default, etc.)
                System.err.println("Error parsing dose: " + medicationStatement.getDose());
            }

            // Set dosage instructions
            Dosage dosage = new Dosage();
            dosage.setText(medicationStatement.getDose() + " " + medicationStatement.getUnit() + " " + medicationStatement.getFrequency());
            dosage.addDoseAndRate()
                    .getDoseQuantity()
                    .setValue(doseValue)
                    .setUnit(medicationStatement.getUnit())
                    .setSystem("http://unitsofmeasure.org");

            medicationRequest.addDosageInstruction(dosage);

            // Set timing
            Timing timing = new Timing();
            timing.setCode(new CodeableConcept().setText(medicationStatement.getFrequency()));
            dosage.setTiming(timing);

            // Set dates
            if (medicationStatement.getStartDate() != null) {
                medicationRequest.setAuthoredOn(Date.from(medicationStatement.getStartDate().atStartOfDay(ZoneOffset.UTC).toInstant()));
            }
            if (medicationStatement.getEndDate() != null) {
                medicationRequest.setDispenseRequest(new MedicationRequest.MedicationRequestDispenseRequestComponent()
                        .setValidityPeriod(new Period()
                                .setStart(Date.from(medicationStatement.getStartDate().atStartOfDay(ZoneOffset.UTC).toInstant()))
                                .setEnd(Date.from(medicationStatement.getEndDate().atStartOfDay(ZoneOffset.UTC).toInstant()))));
            }

            // Set indication
            medicationRequest.setReasonCode(Collections.singletonList(new CodeableConcept().setText(medicationStatement.getIndication())));
        }

        // Set patient reference
        medicationRequest.getSubject().setReference("Patient/" + patientId);

        // Set meta profile for medication request resource
        medicationRequest.getMeta().addProfile("http://fhir.infoway-inforoute.ca/io/psca/StructureDefinition/medicationrequest-ca-ps");

        return new Bundle.BundleEntryComponent().setResource(medicationRequest);
    }

}
