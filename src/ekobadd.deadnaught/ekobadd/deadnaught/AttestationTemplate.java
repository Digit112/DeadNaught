package ekobadd.deadnaught;

/**
* A payload used to construct an attestation.
*/
public class AttestationPayload {
	enum Type {
		CREATE_COMMUNITY,
		CREATE_CHANNEL,
		CREATE_INVITE,
		MESSAGE,
		REVOKE_ATTESTATION
	}
	
	private int payloadMajorVersion;
	private int payloadMinorVersion;
	
	private Type type;
	private String body;
}