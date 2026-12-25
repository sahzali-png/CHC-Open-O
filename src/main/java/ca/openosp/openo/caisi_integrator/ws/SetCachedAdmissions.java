package ca.openosp.openo.caisi_integrator.ws;

import java.util.ArrayList;
import java.util.List;
import jakarta.xml.bind.annotation.XmlType;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import java.io.Serializable;

@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "setCachedAdmissions", propOrder = { "arg0" })
public class SetCachedAdmissions implements Serializable
{
    private static final long serialVersionUID = 1L;
    protected List<CachedAdmission> arg0;
    
    public List<CachedAdmission> getArg0() {
        if (this.arg0 == null) {
            this.arg0 = new ArrayList<CachedAdmission>();
        }
        return this.arg0;
    }
}
