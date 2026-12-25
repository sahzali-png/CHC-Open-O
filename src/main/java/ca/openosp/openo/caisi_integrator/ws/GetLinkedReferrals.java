package ca.openosp.openo.caisi_integrator.ws;

import jakarta.xml.bind.annotation.XmlType;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import java.io.Serializable;

@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "getLinkedReferrals", propOrder = { "sourceCaisiDemographicId" })
public class GetLinkedReferrals implements Serializable
{
    private static final long serialVersionUID = 1L;
    protected Integer sourceCaisiDemographicId;
    
    public Integer getSourceCaisiDemographicId() {
        return this.sourceCaisiDemographicId;
    }
    
    public void setSourceCaisiDemographicId(final Integer sourceCaisiDemographicId) {
        this.sourceCaisiDemographicId = sourceCaisiDemographicId;
    }
}
