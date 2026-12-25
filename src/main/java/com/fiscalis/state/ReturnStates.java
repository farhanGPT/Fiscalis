package com.fiscalis.state;

/**
 * Converts between state objects and the text stored in tax_returns.current_state.
 * The only place that maps a stored code back to a state class (used by the DAO).
 */
public final class ReturnStates {

    private ReturnStates() { }

    public static ReturnState fromCode(String code) {
        switch (code) {
            case "DRAFT":
                return new DraftState();
            case "SUBMITTED":
                return new SubmittedState();
            case "UNDER_AUDIT":
                return new UnderAuditState();
            case "NOTICE_ISSUED":
                return new NoticeIssuedState();
            default:
                throw new IllegalArgumentException("Unknown return state: " + code);
        }
    }

    /** "Under Audit" -> "UNDER_AUDIT". */
    public static String toCode(ReturnState state) {
        return state.getName().toUpperCase().replace(' ', '_');
    }

    /** Turns a stored code into the display name, e.g. "NOTICE_ISSUED" -> "Notice Issued". */
    public static String displayName(String code) {
        return fromCode(code).getName();
    }
}
