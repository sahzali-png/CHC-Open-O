package ca.openosp.openo.caisi_integrator.ws;

import jakarta.xml.bind.annotation.XmlType;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import java.io.Serializable;

@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "getCachedDemographicPreventionsByPreventionId", propOrder = { "preventionId" })
public class GetCachedDemographicPreventionsByPreventionId implements Serializable
{
    private static final long serialVersionUID = 1L;
    protected FacilityIdIntegerCompositePk preventionId;
    
    public FacilityIdIntegerCompositePk getPreventionId() {
        return this.preventionId;
    }
    
    public void setPreventionId(final FacilityIdIntegerCompositePk preventionId) {
        this.preventionId = preventionId;
    }
}
