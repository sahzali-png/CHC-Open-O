package ca.openosp.openo.caisi_integrator.ws;

import jakarta.xml.bind.annotation.XmlSchemaType;
import org.w3._2001.xmlschema.Adapter1;
import jakarta.xml.bind.annotation.adapters.XmlJavaTypeAdapter;
import jakarta.xml.bind.annotation.XmlElement;
import java.util.Calendar;
import jakarta.xml.bind.annotation.XmlType;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import java.io.Serializable;

@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "getDemographicIdPushedAfterDateByRequestingFacility", propOrder = { "arg0" })
public class GetDemographicIdPushedAfterDateByRequestingFacility implements Serializable
{
    private static final long serialVersionUID = 1L;
    @XmlElement(type = String.class)
    @XmlJavaTypeAdapter(Adapter1.class)
    @XmlSchemaType(name = "dateTime")
    protected Calendar arg0;
    
    public Calendar getArg0() {
        return this.arg0;
    }
    
    public void setArg0(final Calendar arg0) {
        this.arg0 = arg0;
    }
}
