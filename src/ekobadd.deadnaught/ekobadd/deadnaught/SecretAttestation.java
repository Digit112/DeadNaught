package ekobadd.deadnaught;

import java.time.Instant;

import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;

public class SecretAttestation {
	private Id<Attestation> id;
	private Id<Attestation> asserter;
	
	private Instant expiration;
	private Instant revocation;
	
	public SecretAttestation(Attestation attestation, KeyGenerator generator) {
		SecretKey key = generator.generateKey();
		key.destroy();
	}
}