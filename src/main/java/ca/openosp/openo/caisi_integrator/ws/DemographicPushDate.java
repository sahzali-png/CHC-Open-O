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
@XmlType(name = "demographicPushDate", propOrder = { "id", "lastPushDate" })
public class DemographicPushDate extends AbstractModel implements Serializable
{
    private static final long serialVersionUID = 1L;
    protected FacilityIdIntegerCompositePk id;
    @XmlElement(type = String.class)
    @XmlJavaTypeAdapter(Adapter1.class)
    @XmlSchemaType(name = "dateTime")
    protected Calendar lastPushDate;
    
    public FacilityIdIntegerCompositePk getId() {
        return this.id;
    }
    
    public void setId(final FacilityIdIntegerCompositePk id) {
        this.id = id;
    }
    
    public Calendar getLastPushDate() {
        return this.lastPushDate;
    }
    
    public void setLastPushDate(final Calendar lastPushDate) {
        this.lastPushDate = lastPushDate;
    }
}
