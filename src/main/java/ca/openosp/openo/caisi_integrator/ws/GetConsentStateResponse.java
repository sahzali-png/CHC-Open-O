package ca.openosp.openo.caisi_integrator.ws;

import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlType;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import java.io.Serializable;

@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "getConsentStateResponse", propOrder = { "_return" })
public class GetConsentStateResponse implements Serializable
{
    private static final long serialVersionUID = 1L;
    @XmlElement(name = "return")
    protected GetConsentTransfer _return;
    
    public GetConsentTransfer getReturn() {
        return this._return;
    }
    
    public void setReturn(final GetConsentTransfer return1) {
        this._return = return1;
    }
}
