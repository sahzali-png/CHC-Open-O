package ca.openosp.openo.caisi_integrator.ws;

import jakarta.xml.bind.annotation.XmlType;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import java.io.Serializable;

@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "getReferralsToProgram", propOrder = { "destinationCaisiProgramId" })
public class GetReferralsToProgram implements Serializable
{
    private static final long serialVersionUID = 1L;
    protected Integer destinationCaisiProgramId;
    
    public Integer getDestinationCaisiProgramId() {
        return this.destinationCaisiProgramId;
    }
    
    public void setDestinationCaisiProgramId(final Integer destinationCaisiProgramId) {
        this.destinationCaisiProgramId = destinationCaisiProgramId;
    }
}
