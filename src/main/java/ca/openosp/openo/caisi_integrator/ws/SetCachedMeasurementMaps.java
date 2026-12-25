package ca.openosp.openo.caisi_integrator.ws;

import java.util.ArrayList;
import java.util.List;
import jakarta.xml.bind.annotation.XmlType;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import java.io.Serializable;

@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "setCachedMeasurementMaps", propOrder = { "arg0" })
public class SetCachedMeasurementMaps implements Serializable
{
    private static final long serialVersionUID = 1L;
    protected List<CachedMeasurementMap> arg0;
    
    public List<CachedMeasurementMap> getArg0() {
        if (this.arg0 == null) {
            this.arg0 = new ArrayList<CachedMeasurementMap>();
        }
        return this.arg0;
    }
}
