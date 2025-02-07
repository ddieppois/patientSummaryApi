package com.phsa.phsalrasmartfhirpatientsummaryapi.services.utils;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.*;
import org.hl7.fhir.r4.model.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class TestDataHelper {

    public static PatientSummaryResponse createSamplePatientSummary() {
        PatientSummaryResponse summary = new PatientSummaryResponse();
        summary.setPatientId("12345");

        summary.setPatientDemographicData(createPatientDemographicData());
        summary.setPatientFullName(summary.getPatientDemographicData().getFirstName() + " " + summary.getPatientDemographicData().getLastName());
        summary.setPractitionerData(createPractitionerData());
        summary.setPractitionerId(summary.getPractitionerData().getPractitionerId());
        summary.setProblemData(Collections.singletonList(createProblemData()));
        summary.setProcedureData(Collections.singletonList(createProcedureData()));
        summary.setMedicationData(createMedicationData());
        summary.setAllergiesIntoleranceData(Collections.singletonList(createAllergiesIntoleranceData()));
        summary.setImmunizationData(createImmunizationData());

        return summary;
    }

    public static List<Bundle.BundleEntryComponent> createSampleBundleEntries() {
        List<Bundle.BundleEntryComponent> entries = new ArrayList<>();

        entries.add(createPatientEntry());
        entries.add(createPractitionerEntry());
        entries.add(createConditionEntry());
        entries.add(createProcedureEntry());
        entries.add(createMedicationStatementEntry());
        entries.add(createAllergyIntoleranceEntry());
        entries.add(createImmunizationEntry());
        entries.add(createBinaryEntry());
        entries.add(createOrganizationEntry());
        entries.add(createObservationEntry());

        return entries;
    }

    private static Bundle.BundleEntryComponent createOrganizationEntry() {
        Organization organization = new Organization();
        organization.setId("606");
        organization.setName("Health Organization");
        organization.setAddress(Collections.singletonList(new Address().addLine("123 Health St").setCity("Wellness City").setState("HC").setPostalCode("12345")));

        return new Bundle.BundleEntryComponent()
                .setResource(organization)
                .setFullUrl("Organization/606");
    }

    private static Bundle.BundleEntryComponent createObservationEntry() {
        Observation observation = new Observation();
        observation.setId("707");
        observation.setCode(new CodeableConcept().addCoding(new Coding("http://loinc.org", "72166-2", "Smoking status")));
        observation.setSubject(new Reference("Patient/12345"));

        return new Bundle.BundleEntryComponent()
                .setResource(observation)
                .setFullUrl("Observation/707");
    }

    private static PatientDemographicData createPatientDemographicData() {
        PatientDemographicData data = new PatientDemographicData();
        data.setFirstName("John");
        data.setLastName("Doe");
        data.setDob(LocalDate.of(1980, 5, 20));
        data.setGender("male");
        data.setGenderIdentity("male");
        data.setHealthNumber("123456789");
        data.setCellPhone("555-555-1234");
        data.setHomePhone("555-555-5678");
        data.setEmail("john.doe@example.com");
        data.setPreferredLanguage("English");
        data.setInterpreterNeeded(false);
        data.setAddressLine("123 Main St, Anytown, USA");
        data.setFamilyContact("Jane Doe");
        data.setRelationship("Spouse");
        data.setFamilyPhone("555-555-4321");
        data.setNotes("Patient has no known allergies.");
        return data;
    }

    private static PractitionerData createPractitionerData() {
        ValueSetData qualification = new ValueSetData();
        qualification.setDisplay("General Practitioner");
        qualification.setCode("General Practitioner");
        PractitionerData data = new PractitionerData();
        data.setFirstName("Dr. Alice");
        data.setLastName("Smith");
        data.setQualification(qualification);
        data.setPhone("555-555-8765");
        data.setAlternatePhone("555-555-8766");
        data.setPrimaryCareProvider(true);
        data.setPractitionerId("456");

        data.setAddressLine("456 Clinic Dr");
        data.setCity("Medicity");
        data.setState("ON");
        data.setPostalCode("A1B 2C3");
        data.setCountry("Canada");
        data.setFax("555-555-8767");

        return data;
    }

    private static ProblemData createProblemData() {
        ProblemData data = new ProblemData();
        data.setProblem("Hypertension");
        data.setOnsetDate(LocalDate.of(2020, 1, 1));
        data.setActive(true);
        data.setNote("Patient experiences occasional high blood pressure.");
        data.setConditionId("789");
        return data;
    }

    private static ProcedureData createProcedureData() {
        ProcedureData data = new ProcedureData();
        data.setProcedure("Appendectomy");
        data.setDatePerformed(LocalDate.of(2019, 5, 20));
        data.setNote("Routine procedure");
        data.setProcedureId("101");
        return data;
    }

    private static MedicationData createMedicationData() {
        MedicationStatementData medication = new MedicationStatementData();
        medication.setMedication("Ibuprofen");
        medication.setDose(200.0);
        medication.setUnit("MG");
        medication.setFrequency("Every 6 hours");
        medication.setPrn(false);
        medication.setStartDate(LocalDate.of(2023, 1, 1));
        medication.setEndDate(LocalDate.of(2023, 2, 1));
        medication.setMedicationId("202");
        medication.setIndication("Pain relief");

        MedicationData data = new MedicationData();
        data.setMedicationStatementList(Collections.singletonList(medication));
        data.setNote("Take Ibuprofen with food to avoid stomach upset.");
        return data;
    }

    private static AllergiesIntoleranceData createAllergiesIntoleranceData() {
        AllergiesIntoleranceData data = new AllergiesIntoleranceData();
        data.setAllergen("Peanuts");
        data.setReaction("Anaphylaxis");
        data.setDateIdentified(LocalDate.of(2018, 8, 15));
        data.setId("303");
        return data;
    }

    private static ImmunizationDataList createImmunizationData() {
        ImmunizationDataList immunizationDataList = new ImmunizationDataList();
        ImmunizationData data = new ImmunizationData();
        data.setImmunizationId("404");
        data.setAgent("Influenza Vaccine");
        data.setDateAdministered(LocalDate.of(2023, 10, 15));
        immunizationDataList.setImmunizationDataList(Collections.singletonList(data));
        immunizationDataList.setNote("Patient received flu shot.");
        return immunizationDataList;
    }

    private static Bundle.BundleEntryComponent createPatientEntry() {
        Patient patient = new Patient();
        patient.setId("12345");
        patient.addName().setFamily("Doe").addGiven("John");
        patient.setBirthDate(java.sql.Date.valueOf(LocalDate.of(1980, 5, 20)));

        return new Bundle.BundleEntryComponent()
                .setResource(patient)
                .setFullUrl("Patient/12345");
    }

    private static Bundle.BundleEntryComponent createPractitionerEntry() {
        Practitioner practitioner = new Practitioner();
        practitioner.setId("456");
        practitioner.addName().setFamily("Smith").addGiven("Dr. Alice");

        return new Bundle.BundleEntryComponent()
                .setResource(practitioner)
                .setFullUrl("Practitioner/456");
    }

    private static Bundle.BundleEntryComponent createConditionEntry() {
        Condition condition = new Condition();
        condition.setId("789");
        condition.setCode(new CodeableConcept().addCoding(new Coding("http://snomed.info/sct", "38341003", "Hypertension")));
        condition.setSubject(new Reference("Patient/12345"));

        return new Bundle.BundleEntryComponent()
                .setResource(condition)
                .setFullUrl("Condition/789");
    }

    private static Bundle.BundleEntryComponent createProcedureEntry() {
        Procedure procedure = new Procedure();
        procedure.setId("101");
        procedure.setCode(new CodeableConcept().addCoding(new Coding("http://snomed.info/sct", "80146002", "Appendectomy")));
        procedure.setSubject(new Reference("Patient/12345"));

        return new Bundle.BundleEntryComponent()
                .setResource(procedure)
                .setFullUrl("Procedure/101");
    }

    private static Bundle.BundleEntryComponent createMedicationStatementEntry() {
        MedicationStatement medicationStatement = new MedicationStatement();
        medicationStatement.setId("202");
        medicationStatement.setMedication(new CodeableConcept().addCoding(new Coding("http://www.nlm.nih.gov/research/umls/rxnorm", "5640", "Ibuprofen")));
        medicationStatement.setSubject(new Reference("Patient/12345"));

        return new Bundle.BundleEntryComponent()
                .setResource(medicationStatement)
                .setFullUrl("MedicationStatement/202");
    }

    private static Bundle.BundleEntryComponent createAllergyIntoleranceEntry() {
        AllergyIntolerance allergyIntolerance = new AllergyIntolerance();
        allergyIntolerance.setId("303");
        allergyIntolerance.setCode(new CodeableConcept().addCoding(new Coding("http://snomed.info/sct", "91935009", "Peanut allergy")));
        allergyIntolerance.setPatient(new Reference("Patient/12345"));

        return new Bundle.BundleEntryComponent()
                .setResource(allergyIntolerance)
                .setFullUrl("AllergyIntolerance/303");
    }

    private static Bundle.BundleEntryComponent createImmunizationEntry() {
        Immunization immunization = new Immunization();
        immunization.setId("404");
        immunization.setVaccineCode(new CodeableConcept().addCoding(new Coding("http://hl7.org/fhir/sid/cvx", "140", "Influenza Vaccine")));
        immunization.setPatient(new Reference("Patient/12345"));

        return new Bundle.BundleEntryComponent()
                .setResource(immunization)
                .setFullUrl("Immunization/404");
    }

    private static Bundle.BundleEntryComponent createBinaryEntry() {
        Binary binary = new Binary();
        binary.setId("505");
        binary.setContentType("application/pdf");

        return new Bundle.BundleEntryComponent()
                .setResource(binary)
                .setFullUrl("Binary/505");
    }
}
