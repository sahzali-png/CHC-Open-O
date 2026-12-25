package ca.openosp.openo.caisi_integrator.ws;

import jakarta.xml.bind.annotation.XmlType;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import java.io.Serializable;

@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "getDemographicByFacilityIdAndDemographicId", propOrder = { "integratorFacilityId", "caisiDemographicId" })
public class GetDemographicByFacilityIdAndDemographicId implements Serializable
{
    private static final long serialVersionUID = 1L;
    protected Integer integratorFacilityId;
    protected Integer caisiDemographicId;
    
    public Integer getIntegratorFacilityId() {
        return this.integratorFacilityId;
    }
    
    public void setIntegratorFacilityId(final Integer integratorFacilityId) {
        this.integratorFacilityId = integratorFacilityId;
    }
    
    public Integer getCaisiDemographicId() {
        return this.caisiDemographicId;
    }
    
    public void setCaisiDemographicId(final Integer caisiDemographicId) {
        this.caisiDemographicId = caisiDemographicId;
    }
}
