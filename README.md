# DeadNaught

An open-source, end-to-end encrypted, high-capacity, featureful group chat.

## Privacy and Security

DeadNaught is an open-source client-server pair. The server is zero-knowledge, meaning it cannot read the contents of anything being transmitted through it. While knowing nothing of the contents of its messages, it also serves to protect its members from each other by acting as a proxy to prevent anything other than the content of anonymous messages from passing between clients. A server can be host to many *communities*, each of which is a collection of channels.

DeadNaught uses a hierarchical PKI system to facilitate administration and role-based access control for fine-grained permissions.

## Implementation Basics

DeadNaught communities consist of many certificates deriving their authority from the community owner (or owners in the case of key escrow). The root certificate holder (or holders) therefore maintains total authority over the community. Descending certificates grant permissions to users and to roles as well as granting roles to users. The most basic permission is community membership which grants read permission to all public channels. The server does not know the details of a certificate, it knows only who created it and to whom it applies, which is sufficient to determine whether a given recipient has need-to-know for a permission.

All messages to the server take the form of an attestation. All attestations contain an author field, identified by their public key, and a list of recipients who may be individuals, roles, or channels. After that, the attestation contains an encrypted body. An attestation can do the following things, in no particular order.

- Send a message to a DM, group DM, or channel.
- Assign a permission to an individual or role.
- Assign a role to an individual.
- Create a community or channel.
- Create a group DM.
- Invite a user to a community.

### DMs vs. Communities

A DM is simple because each participant can simply address and send typical enveloped messages to one another without compromising security or performance. In a group DM, although the message body is encrypted by a common single-use symmetric key, the symmetric key must be re-encrypted and re-sent to every recipient in the group for each message. This has the benefit of not requiring a shared private key but the drawback of scaling linearly with the number of participants.

A community works on the principle of key-sharing instead. A shared private key confers membership to a community and allows decryption of its messages. It does not allow writing, necessarily, which is a permission conferred by a chain of trust descending from the server owner - typically issued directly in conjunction with the shared server private key which constitutes an invitation.

### Private Key Exchange

Private key exchange requires perfect forward secrecy which is why it is performed using single-use pre-shared public keys uploaded to the server by the invitee ahead of time. Upon the receipt of the invitation, the private key is deleted by the host such that it cannot possibly 