package ekobadd.deadnaught;

import java.time.Instant;

/**
* A digitally signed statement by an individual asserting the use of their rights.
* <p>
* An attestation is at the core of the trust model of DeadNaught. Attestations form chains of trust leading to the root of trust - the CREATE_COMMUNITY attestation.
* <p>
* Attestations have an instant of invalidation (the lesser of the expiration and revocation instants)
*/
public final class Attestation {
	enum Type {
		CREATE_COMMUNITY, CREATE_STRATA, CREATE_INVITE,
		ASSIGN_PERMISSION, ASSIGN_ROLE,
		REPLACE_ATTESTATION,
		MESSAGE
	}
	
	/** ID of this attestation. */
	private Id<Attestation> id;
	
	/** ID of the asserting attestation(s) - if any - that justifies this one. */
	private Id<Attestation>[] asserter;
	
	/** Instant of expiration after which this attestation can no longer be used as an asserter. */
	private Instant expiration;
	
	/** Instant of revocation - functionally identical to expiration but stored separately for bookkeeping and display purposes. */
	private Instant revocation;
	
	/* End Plaintext Portion - Below encrypted in transit */
	
	/** Author of the attestation and signatory. */
	private Identity author;
	
	/** Used by author to sign the attestation. */
	private String signatureAlgorithm;
	
	private String body;
	
	protected Instant getExpiration() {
		return expiration;
	}
	
	/** Returns the time after which this attestation may not be used as an asserter. */
	public Instant getInstantOfInvalidation() {
		if (revocation == null && expiration == null) return Instant.MAX;
		else if (revocation == null)                  return expiration;
		else if (expiration == null)                  return revocation;
		else if (revocation.isBefore(expiration))     return revocation;
		else                                          return expiration;
	}
}