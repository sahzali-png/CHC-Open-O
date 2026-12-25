package ca.openosp.openo.caisi_integrator.ws;

import java.util.ArrayList;
import jakarta.xml.bind.annotation.XmlElement;
import java.util.List;
import jakarta.xml.bind.annotation.XmlType;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import java.io.Serializable;

@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "getLinkedCachedDemographicFormsResponse", propOrder = { "_return" })
public class GetLinkedCachedDemographicFormsResponse implements Serializable
{
    private static final long serialVersionUID = 1L;
    @XmlElement(name = "return")
    protected List<CachedDemographicForm> _return;
    
    public List<CachedDemographicForm> getReturn() {
        if (this._return == null) {
            this._return = new ArrayList<CachedDemographicForm>();
        }
        return this._return;
    }
}
