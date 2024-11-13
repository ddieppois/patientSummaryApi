package com.phsa.phsalrasmartfhirpatientsummaryapi.services.utils;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.*;

import java.time.LocalDate;
import java.util.Collections;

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
        summary.setImmunizationData(Collections.singletonList(createImmunizationData()));

        return summary;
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
        data.setAddress("456 Clinic Dr, Medicity");
        data.setFax("555-555-8767");
        data.setPractitionerId("456");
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
        medication.setDose("200 mg");
        medication.setFrequency("Every 6 hours");
        medication.setPrn(false);
        medication.setStartDate(LocalDate.of(2023, 1, 1));
        medication.setEndDate(LocalDate.of(2023, 2, 1));
        medication.setMedicationId("202");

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

    private static ImmunizationData createImmunizationData() {
        ImmunizationData data = new ImmunizationData();
        data.setImmunizationId("404");
        data.setAgent("Influenza Vaccine");
        data.setDateAdministered(LocalDate.of(2023, 10, 15));
        return data;
    }

}
