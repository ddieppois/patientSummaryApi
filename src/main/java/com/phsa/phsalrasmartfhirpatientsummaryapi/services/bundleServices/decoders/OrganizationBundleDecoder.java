package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.decoders;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.OrganizationData;
import lombok.extern.slf4j.Slf4j;
import org.hl7.fhir.r4.model.*;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.stream.Collectors;

@Service
@Slf4j
public class OrganizationBundleDecoder implements BundleDecoder {

    /**
     * Decodes the Organization data from a FHIR Bundle and updates the PatientSummaryResponse.
     *
     * @param bundle                 The FHIR Bundle containing Organization resources.
     * @param patientSummaryResponse The response object to populate with Organization data.
     * @return Updated PatientSummaryResponse with extracted Organization information.
     */
    @Override
    public PatientSummaryResponse decodeBundle(Bundle bundle, PatientSummaryResponse patientSummaryResponse) {
        if (bundle == null || patientSummaryResponse == null) {
            log.error("Bundle or PatientSummaryResponse is null. Cannot process organization data.");
            return patientSummaryResponse;
        }

        // Find the Organization resource in the bundle
        Optional<Organization> organizationOpt = bundle.getEntry().stream()
                .filter(entry -> entry.getResource() instanceof Organization)
                .map(entry -> (Organization) entry.getResource())
                .findFirst();

        if (organizationOpt.isEmpty()) {
            log.warn("No Organization resource found in the bundle.");
            return patientSummaryResponse;
        }

        Organization organization = organizationOpt.get();
        OrganizationData organizationData = new OrganizationData();

        // Extract Organization ID
        String organizationId = organization.getIdElement().getIdPart();
        organizationData.setOrganizationId(organizationId);
        patientSummaryResponse.setManagingOrganizationId(organizationId);

        // Extract Name
        if (organization.hasName()) {
            organizationData.setName(organization.getName());
        }

        // Extract Organization Type
        if (!organization.getType().isEmpty()) {
            CodeableConcept typeConcept = organization.getTypeFirstRep();
            if (!typeConcept.getCoding().isEmpty()) {
                Coding typeCoding = typeConcept.getCodingFirstRep();
                organizationData.setTypeOfOrganization(typeCoding.getDisplay());
            }
        }

        // Extract Telecom Information (Phone & Email)
        for (ContactPoint telecom : organization.getTelecom()) {
            if (telecom.getSystem() == ContactPoint.ContactPointSystem.PHONE) {
                organizationData.setPhone(telecom.getValue());
            } else if (telecom.getSystem() == ContactPoint.ContactPointSystem.EMAIL) {
                organizationData.setEmail(telecom.getValue());
            }
        }

        // Extract Address
        if (!organization.getAddress().isEmpty()) {
            organization.getAddress().stream().findFirst().ifPresent(address -> {
                organizationData.setAddressLine(
                        address.getLine().stream()
                                .map(StringType::getValue) // Convert StringType to String
                                .collect(Collectors.joining(", ")) // Join with a comma
                );
                organizationData.setCity(address.getCity());
                organizationData.setState(address.getState());
                organizationData.setPostalCode(address.getPostalCode());
                organizationData.setCountry(address.getCountry());
            });
        }

        // Assign the extracted organization data to PatientSummaryResponse
        patientSummaryResponse.setOrganizationData(organizationData);
        log.info("Successfully extracted Organization data for Organization ID: {}", organizationId);

        return patientSummaryResponse;
    }
}
