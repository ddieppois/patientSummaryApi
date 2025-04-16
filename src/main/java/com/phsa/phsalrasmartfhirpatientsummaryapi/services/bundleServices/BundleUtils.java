package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices;

import org.hl7.fhir.r4.model.Bundle;

public class BundleUtils {

    // Patient resource-related constants
    public static final String PATIENT_PROFILE_URL = "http://fhir.infoway-inforoute.ca/io/psca/StructureDefinition/patient-ca-ps";
    public static final String PATIENT_IDENTIFIER_SYSTEM = "https://fhir.infoway-inforoute.ca/NamingSystem/ca-bc-patient-healthcare-id";
    public static final String PATIENT_RECORDED_GENDER_EXTENSION_URL = "http://hl7.org/fhir/StructureDefinition/individual-recordedSexOrGender";
    public static final String PATIENT_INTERPRETER_NEEDED_EXTENSION_URL = "http://hl7.org/fhir/StructureDefinition/patient-interpreterRequired";
    public static final String SYSTEM_V2_0203 = "http://terminology.hl7.org/CodeSystem/v2-0203";

    // Practitioner resource-related constants
    public static final String PRACTITIONER_PROFILE_URL = "http://hl7.org/fhir/ca/baseline/StructureDefinition/profile-practitioner";
    public static final String PRACTITIONER_IDENTIFIER_SYSTEM = "https://health.gov.bc.ca/fhir/NamingSystem/ca-bc-ministry-practitioner-id";
    public static final String PRACTITIONER_QUALIFICATION_SYSTEM_URL = "http://terminology.hl7.org/CodeSystem/v2-0360";

    // Organization resource-related constants
    public static final String ORGANIZATION_PROFILE_URL = "http://hl7.org/fhir/ca/baseline/StructureDefinition/profile-organization";
    public static final String ORGANIZATION_TYPE_SYSTEM = "http://terminology.hl7.org/CodeSystem/organization-type";

    // Observation resource-related constants
    public static final String OBSERVATION_SMOKING_PROFILE_URL = "http://fhir.infoway-inforoute.ca/io/psca/StructureDefinition/observation-tobaccouse-ca-ps";
    public static final String OBSERVATION_ALCOHOL_PROFILE_URL = "http://fhir.infoway-inforoute.ca/io/psca/StructureDefinition/observation-alcoholuse-ca-ps";

    // Condition resource-related constants
    public static final String CONDITION_VERIFICATION_STATUS_SYSTEM = "http://terminology.hl7.org/CodeSystem/condition-ver-status";
    public static final String CONDITION_VERIFICATION_STATUS_CONFIRMED = "confirmed";
    public static final String CONDITION_CATEGORY_SYSTEM = "http://terminology.hl7.org/CodeSystem/condition-category";
    public static final String CONDITION_CATEGORY_PROBLEM_LIST = "problem-list-item";
    public static final String CONDITION_CLINICAL_STATUS_SYSTEM = "http://terminology.hl7.org/CodeSystem/condition-clinical";
    public static final String CONDITION_CLINICAL_STATUS_ACTIVE = "active";
    public static final String CONDITION_CLINICAL_STATUS_INACTIVE = "inactive";

    // Procedure resource-related constants
    public static final String PROCEDURE_PROFILE_URL = "http://fhir.infoway-inforoute.ca/io/psca/StructureDefinition/procedure-ca-ps";

    // MedicationStatement resource-related constants
    public static final String MEDICATION_STATEMENT_PROFILE_URL = "http://fhir.infoway-inforoute.ca/io/psca/StructureDefinition/medicationstatement-ca-ps";
    public static final String MEDICATION_STATEMENT_SYSTEM = "http://hl7.org/fhir/NamingSystem/ca-hc-din";
    public static final String OSCAR_MEDICATION_STATEMENT_SYSTEM = "https://www.canada.ca/en/health-canada/services/drugs-health-products/drug-products/fact-sheets/drug-identification-number.html";

    // AllergyIntolerance resource-related constants
    public static final String ALLERGY_INTOLERANCE_PROFILE_URL = "http://fhir.infoway-inforoute.ca/io/psca/StructureDefinition/allergyintolerance-ca-ps";
    public static final String ALLERGY_INTOLERANCE_CLINICAL_STATUS_SYSTEM = "http://terminology.hl7.org/CodeSystem/allergyintolerance-clinical";
    public static final String ALLERGY_INTOLERANCE_VERIFICATION_STATUS_SYSTEM = "http://terminology.hl7.org/CodeSystem/allergyintolerance-verification";

    // Immunization resource-related constants
    public static final String IMMUNIZATION_PROFILE_URL = "http://fhir.infoway-inforoute.ca/io/psca/StructureDefinition/immunization-ca-ps";

    // Composition resource-related constants
    public static final String COMPOSITION_PROFILE_URL = "http://fhir.infoway-inforoute.ca/io/psca/StructureDefinition/composition-ca-ps";
    public static final String COMPOSITION_TYPE_SYSTEM = "http://loinc.org";
    public static final String COMPOSITION_IDENTIFIER_SYSTEM = "http://example.org/NamingSystem/composition-identifier";
    public static final String COMPOSITION_TYPE_CODE = "60591-5";
    public static final String COMPOSITION_TYPE_DISPLAY = "Patient summary Document";

    // Bundle metadata constants
    public static final String BUNDLE_PROFILE = "http://fhir.infoway-inforoute.ca/io/psca/StructureDefinition/bundle-ca-ps";
    public static final String BUNDLE_IDENTIFIER_SYSTEM = "http://fictional-identifier-system-uri.com";
    public static final String BUNDLE_IDENTIFIER_VALUE = "Bundle-Default";
    public static final String BUNDLE_TITLE = "PatientSummary";

    // Section LOINC codes for Composition
    public static final String SECTION_CONDITION_CODE = "11450-4";
    public static final String SECTION_CONDITION_DISPLAY = "History of Problems";

    public static final String SECTION_PROCEDURE_CODE = "47519-4";
    public static final String SECTION_PROCEDURE_DISPLAY = "Surgical Procedures";

    public static final String SECTION_MEDICATION_CODE = "10160-0";
    public static final String SECTION_MEDICATION_DISPLAY = "History of medication use";

    public static final String SECTION_IMMUNIZATION_CODE = "11369-6";
    public static final String SECTION_IMMUNIZATION_DISPLAY = "History of immunizations";

    public static final String SECTION_ALLERGY_INTOLERANCE_CODE = "48765-2";
    public static final String SECTION_ALLERGY_INTOLERANCE_DISPLAY = "Allergies and Adverse Reactions";

    public static final String SECTION_ADVANCED_DIRECTIVES_CODE = "42348-3";
    public static final String SECTION_ADVANCED_DIRECTIVES_DISPLAY = "Advanced Directives";

    public static final String SECTION_FAMILY_HISTORY_CODE = "10157-6";
    public static final String SECTION_FAMILY_HISTORY_DISPLAY = "Family History";

    // Observation resource-related constants
    public static final String OBSERVATION_CATEGORY_URL = "http://terminology.hl7.org/CodeSystem/observation-category";
    public static final String OBSERVATION_SOCIAL_HISTORY_CODE = "social-history";
    public static final String SECTION_SOCIAL_HISTORY_CODE = "29762-2";
    public static final String OBSERVATION_SOCIAL_HISTORY_DISPLAY = "Social History";

    public static final String PATIENT_CONTACT_RELATIONSHIP_SYSTEM = "http://terminology.hl7.org/CodeSystem/v2-0131";

    public static final String LOINC_SYSTEM = "http://loinc.org";
    public static final String SNOMED_SYSTEM = "http://snomed.info/sct";
    // Default ranks for telecom
    public static final int DEFAULT_HOME_PHONE_RANK = 2;
    public static final int DEFAULT_MOBILE_PHONE_RANK = 1;

    /**
     * Creates a BundleEntryRequestComponent for a given HTTP method, resource type, and URL.
     *
     * @param method       The HTTP method (e.g., POST, PUT, DELETE).
     * @param resourceType The resource type (e.g., "Patient", "Observation").
     * @param resourceId   The resource ID or relative URL (e.g., "Patient/1", or null for POST).
     * @return A configured Bundle.BundleEntryRequestComponent object.
     */
    public static Bundle.BundleEntryRequestComponent createRequestObject(
            Bundle.HTTPVerb method, String resourceType, String resourceId) {

        String url = (resourceId != null && !resourceId.isEmpty())
                ? resourceType + "/" + resourceId
                : resourceType;

        return new Bundle.BundleEntryRequestComponent()
                .setMethod(method)
                .setUrl(url);
    }

}
