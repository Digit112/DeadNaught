package ekobadd.deadnaught;

/**
* A digitally signed and encrypted statement, typically the descendant of a chain of trust originating with a server owner's root attestation.
*/
public class Attestation {
	private Attestation asserter;
	
	private Identity author;
	private Identity[] subjects;
	
	/** Java SE Security API Standard Algorithm Name */
	private String signatureAlgorithm;
	
	private byte[] payload;
	private byte[] signature;
}