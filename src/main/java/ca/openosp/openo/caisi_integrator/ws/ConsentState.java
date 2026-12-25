package ca.openosp.openo.caisi_integrator.ws;

import jakarta.xml.bind.annotation.XmlEnum;
import jakarta.xml.bind.annotation.XmlType;

@XmlType(name = "consentState")
@XmlEnum
public enum ConsentState
{
    ALL, 
    SOME, 
    NONE;
    
    public String value() {
        return this.name();
    }
    
    public static ConsentState fromValue(final String s) {
        return valueOf(s);
    }
}
