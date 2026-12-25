package ca.openosp.openo.utility;

import ca.openosp.openo.managers.SecurityInfoManager;

/**
 * Patient-level authorization checks for actions that take a patient (demographic) number from the request.
 *
 * <p>A role-level check such as {@code hasPrivilege(info, "_con", "r", null)} answers "may this user use this
 * feature at all". It does not stop a user from changing the {@code demographicNo} parameter to read or change
 * a patient that the clinic has locked away from them. This class adds the patient-level half: the user must
 * hold read access to {@code _demographic} for that specific patient, and the patient must not be marked
 * "no access" for the user on {@code _demographic$&lt;id&gt;} or {@code _eChart$&lt;id&gt;}
 * (see {@link SecurityInfoManager#isAllowedAccessToPatientRecord(LoggedInInfo, Integer)}).</p>
 *
 * @since 2026-12-25
 */
public final class PatientAccessGuard {

    private PatientAccessGuard() {
    }

    /**
     * Parses a patient number taken from a request parameter.
     *
     * @param value String the raw parameter value, may be null
     * @return Integer the patient number, or null when the value is null or blank
     * @throws SecurityException if the value is present but is not a positive whole number
     */
    public static Integer parseDemographicNo(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        try {
            int parsed = Integer.parseInt(value.trim());
            if (parsed <= 0) {
                throw new SecurityException("invalid patient number");
            }
            return parsed;
        } catch (NumberFormatException e) {
            throw new SecurityException("invalid patient number");
        }
    }

    /**
     * Requires the logged-in user to be allowed to see the given patient.
     *
     * @param loggedInInfo LoggedInInfo the current user's session information
     * @param demographicNo Integer the patient number; null is rejected
     * @throws SecurityException if the patient number is missing or the user may not access that patient
     */
    public static void requirePatientAccess(LoggedInInfo loggedInInfo, Integer demographicNo) {
        requirePatientAccess(loggedInInfo, demographicNo, null, null);
    }

    /**
     * Requires the logged-in user to be allowed to see the given patient and, optionally, to hold one more
     * security object for that patient.
     *
     * @param loggedInInfo LoggedInInfo the current user's session information
     * @param demographicNo Integer the patient number; null is rejected
     * @param objectName String one security object (not a comma-separated list) to check for this patient,
     *                   or null for none
     * @param right String the right required on objectName ("r", "u", "w" or "x"); ignored when objectName is null
     * @throws SecurityException if the patient number is missing or the user may not access that patient
     */
    public static void requirePatientAccess(LoggedInInfo loggedInInfo, Integer demographicNo, String objectName,
                                            String right) {
        if (loggedInInfo == null || demographicNo == null) {
            throw new SecurityException("patient access denied");
        }
        SecurityInfoManager securityInfoManager = SpringUtils.getBean(SecurityInfoManager.class);
        String patient = String.valueOf(demographicNo);
        boolean allowed = securityInfoManager.hasPrivilege(loggedInInfo, "_demographic", "r", patient)
                && securityInfoManager.isAllowedAccessToPatientRecord(loggedInInfo, demographicNo)
                && (objectName == null || securityInfoManager.hasPrivilege(loggedInInfo, objectName, right, patient));
        if (!allowed) {
            throw new SecurityException("patient access denied");
        }
    }
}
