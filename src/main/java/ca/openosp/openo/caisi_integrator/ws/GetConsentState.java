package ca.openosp.openo.caisi_integrator.ws;

import jakarta.xml.bind.annotation.XmlType;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import java.io.Serializable;

@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "getConsentState", propOrder = { "integratorFacilityAndDemographicId" })
public class GetConsentState implements Serializable
{
    private static final long serialVersionUID = 1L;
    protected FacilityIdIntegerCompositePk integratorFacilityAndDemographicId;
    
    public FacilityIdIntegerCompositePk getIntegratorFacilityAndDemographicId() {
        return this.integratorFacilityAndDemographicId;
    }
    
    public void setIntegratorFacilityAndDemographicId(final FacilityIdIntegerCompositePk integratorFacilityAndDemographicId) {
        this.integratorFacilityAndDemographicId = integratorFacilityAndDemographicId;
    }
}
