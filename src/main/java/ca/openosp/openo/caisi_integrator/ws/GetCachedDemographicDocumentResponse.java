package ca.openosp.openo.caisi_integrator.ws;

import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlType;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import java.io.Serializable;

@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "getCachedDemographicDocumentResponse", propOrder = { "_return" })
public class GetCachedDemographicDocumentResponse implements Serializable
{
    private static final long serialVersionUID = 1L;
    @XmlElement(name = "return")
    protected CachedDemographicDocument _return;
    
    public CachedDemographicDocument getReturn() {
        return this._return;
    }
    
    public void setReturn(final CachedDemographicDocument return1) {
        this._return = return1;
    }
}
