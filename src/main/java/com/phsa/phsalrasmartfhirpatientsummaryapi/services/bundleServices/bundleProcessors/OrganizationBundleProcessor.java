package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.bundleProcessors;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.OrganizationData;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.EmrResourcesRequestService;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.ContactPoint;
import org.hl7.fhir.r4.model.Organization;
import org.hl7.fhir.r4.model.Address;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.springframework.stereotype.Service;

import java.util.List;

import static com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.BundleUtils.*;

@Service
public class OrganizationBundleProcessor extends AbstractBundleProcessor implements BundleProcessors {

    public OrganizationBundleProcessor(EmrResourcesRequestService emrResourcesRequestService) {
        super(emrResourcesRequestService);
    }

    @Override
    public List<Bundle.BundleEntryComponent> processBundleResource(PatientSummaryResponse patientSummaryResponse, String authorizationHeader) {
        OrganizationData organizationData = patientSummaryResponse.getOrganizationData();
        if (organizationData == null) {
            return List.of();
        }

        // Create Organization resource
        Organization organization = new Organization();
        organization.setId(organizationData.getOrganizationId());

        // Set meta profile
        organization.getMeta().addProfile(ORGANIZATION_PROFILE_URL);

        // Set name
        if (organizationData.getName() != null) {
            organization.setName(organizationData.getName());
        }

        // Set type
        if (organizationData.getTypeOfOrganization() != null) {
            organization.setType(List.of(new CodeableConcept()
                    .addCoding(new Coding()
                            .setSystem(ORGANIZATION_TYPE_SYSTEM)
                            .setCode(organizationData.getTypeOfOrganization())
                            .setDisplay(organizationData.getTypeOfOrganization()))));
        }

        // Set telecom details
        if (organizationData.getPhone() != null) {
            organization.addTelecom(new ContactPoint()
                    .setSystem(ContactPoint.ContactPointSystem.PHONE)
                    .setValue(organizationData.getPhone())
                    .setUse(ContactPoint.ContactPointUse.WORK));
        }

        if (organizationData.getEmail() != null) {
            organization.addTelecom(new ContactPoint()
                    .setSystem(ContactPoint.ContactPointSystem.EMAIL)
                    .setValue(organizationData.getEmail())
                    .setUse(ContactPoint.ContactPointUse.WORK));
        }

        // Set address
        if (organizationData.getAddressLine() != null) {
            Address address = new Address()
                    .addLine(organizationData.getAddressLine())
                    .setCity(organizationData.getCity())
                    .setState(organizationData.getState())
                    .setPostalCode(organizationData.getPostalCode())
                    .setCountry(organizationData.getCountry());
            organization.addAddress(address);
        }

        // Create organization bundle entry
        Bundle.BundleEntryComponent organizationEntry = new Bundle.BundleEntryComponent()
                .setResource(organization)
                .setFullUrl(FULL_URL_BASE + "Organization/" + organizationData.getOrganizationId());

        return List.of(organizationEntry);
    }
}
