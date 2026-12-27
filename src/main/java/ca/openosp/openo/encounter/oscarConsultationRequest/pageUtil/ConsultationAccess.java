package ca.openosp.openo.encounter.oscarConsultationRequest.pageUtil;

import ca.openosp.openo.commn.dao.ConsultationRequestDao;
import ca.openosp.openo.commn.model.ConsultationRequest;
import ca.openosp.openo.utility.LoggedInInfo;
import ca.openosp.openo.utility.PatientAccessGuard;
import ca.openosp.openo.utility.SpringUtils;

/**
 * Authorization checks shared by the consultation request and fax actions.
 * <p>
 * Both actions take the patient number and the consultation request id from the request. These checks make
 * sure the user may work with that patient's chart, and that an existing consultation really belongs to the
 * posted patient, so a request id for another patient's consultation cannot be read, changed or faxed.
 *
 * @since 2026-12-27
 */
final class ConsultationAccess {

    private ConsultationAccess() {
    }

    /**
     * Requires access to the patient's chart plus the given consultation privilege.
     *
     * @param loggedInInfo LoggedInInfo the current user
     * @param demographicNo String the posted patient number
     * @param right String the consultation right needed ("r" to view or fax, "w" to create or change)
     * @return Integer the parsed patient number
     * @throws SecurityException if the number is blank or invalid, or the user may not access the patient
     */
    static Integer requirePatient(LoggedInInfo loggedInInfo, String demographicNo, String right) {
        Integer demographicId = PatientAccessGuard.parseDemographicNo(demographicNo);
        PatientAccessGuard.requirePatientAccess(loggedInInfo, demographicId, "_con", right);
        return demographicId;
    }

    /**
     * Requires that the stored consultation request exists and belongs to the given patient.
     *
     * @param requestId String the posted consultation request id
     * @param demographicId Integer the patient the caller has already been authorized for
     * @return ConsultationRequest the stored consultation request
     * @throws SecurityException if the id is invalid, the consultation does not exist, or it belongs to
     *                           another patient
     */
    static ConsultationRequest requireConsultationOf(String requestId, Integer demographicId) {
        int id;
        try {
            id = Integer.parseInt(requestId == null ? "" : requestId.trim());
        } catch (NumberFormatException e) {
            throw new SecurityException("invalid consultation request id");
        }
        ConsultationRequestDao dao = (ConsultationRequestDao) SpringUtils.getBean(ConsultationRequestDao.class);
        ConsultationRequest consultation = dao.find(id);
        if (consultation == null || demographicId == null || !demographicId.equals(consultation.getDemographicId())) {
            throw new SecurityException("consultation request does not belong to this patient");
        }
        return consultation;
    }
}
