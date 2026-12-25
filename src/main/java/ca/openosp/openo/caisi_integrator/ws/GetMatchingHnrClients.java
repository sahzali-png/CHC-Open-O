package ca.openosp.openo.caisi_integrator.ws;

import ca.openosp.openo.ws.MatchingClientParameters;
import jakarta.xml.bind.annotation.XmlType;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import java.io.Serializable;

@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "getMatchingHnrClients", propOrder = { "arg0" })
public class GetMatchingHnrClients implements Serializable
{
    private static final long serialVersionUID = 1L;
    protected MatchingClientParameters arg0;
    
    public MatchingClientParameters getArg0() {
        return this.arg0;
    }
    
    public void setArg0(final MatchingClientParameters arg0) {
        this.arg0 = arg0;
    }
}
