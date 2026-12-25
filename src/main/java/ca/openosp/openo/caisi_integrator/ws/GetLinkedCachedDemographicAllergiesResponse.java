package ca.openosp.openo.caisi_integrator.ws;

import java.util.ArrayList;
import jakarta.xml.bind.annotation.XmlElement;
import java.util.List;
import jakarta.xml.bind.annotation.XmlType;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import java.io.Serializable;

@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "getLinkedCachedDemographicAllergiesResponse", propOrder = { "_return" })
public class GetLinkedCachedDemographicAllergiesResponse implements Serializable
{
    private static final long serialVersionUID = 1L;
    @XmlElement(name = "return")
    protected List<CachedDemographicAllergy> _return;
    
    public List<CachedDemographicAllergy> getReturn() {
        if (this._return == null) {
            this._return = new ArrayList<CachedDemographicAllergy>();
        }
        return this._return;
    }
}
