package ca.openosp.openo.caisi_integrator.ws;

import java.util.ArrayList;
import jakarta.xml.bind.annotation.XmlElement;
import ca.openosp.openo.ws.MatchingClientScore;
import java.util.List;
import jakarta.xml.bind.annotation.XmlType;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import java.io.Serializable;

@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "getMatchingHnrClientsResponse", propOrder = { "_return" })
public class GetMatchingHnrClientsResponse implements Serializable
{
    private static final long serialVersionUID = 1L;
    @XmlElement(name = "return")
    protected List<MatchingClientScore> _return;
    
    public List<MatchingClientScore> getReturn() {
        if (this._return == null) {
            this._return = new ArrayList<MatchingClientScore>();
        }
        return this._return;
    }
}
