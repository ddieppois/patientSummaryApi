package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices;

public class BundleUtils {

    public static final String PATIENT_PROFILE_URL = "http://fhir.infoway-inforoute.ca/io/psca/StructureDefinition/patient-ca-ps";
    public static final String PATIENT_IDENTIFIER_SYSTEM = "\"https://fhir.infoway-inforoute.ca/NamingSystem/ca-bc-patient-healthcare-id";
    public static final String PATIENT_RECORDED_GENDER_EXTENSION_URL = "http://hl7.org/fhir/StructureDefinition/individual-recordedSexOrGender";
    public static final String PATIENT_INTERPRETER_NEEDED_EXTENSION_URL = "http://hl7.org/fhir/StructureDefinition/patient-interpreterRequired";

    public static final String PRACTITIONER_PROFILE_URL = "http://hl7.org/fhir/ca/baseline/StructureDefinition/profile-practitioner";
    public static final String PRACTITIONER_IDENTIFIER_SYSTEM = "http://www.example.org/practitioners";

    public static final int DEFAULT_HOME_PHONE_RANK = 2;
    public static final int DEFAULT_MOBILE_PHONE_RANK = 1;

    public static final String FULL_URL_BASE = "https://apps-health.kai-oscar.com/kaiemr/api/fhir/r4/clinic/";
    public static final String BUNDLE_TITLE = "Bundle";
    public static final String BUNDLE_PROFILE = "http://fhir.infoway-inforoute.ca/io/psca/StructureDefinition/bundle-ca-ps";
    public static final String BUNDLE_IDENTIFIER_SYSTEM = "http://fictional-identifier-system-uri.com";
    public static final String BUNDLE_IDENTIFIER_VALUE = "Bundle-Default";
    public static final String SNOMED_INFO_SCT_SYSTEM = "http://snomed.info/sct";
    public static final String UNKOWN_SYSTEM = "unknown-system";
}
