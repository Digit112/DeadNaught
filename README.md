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

### Identities and Attestations

There are four kinds of identities: `MEMBER`, `ROLE`, `CHANNEL`, and `SERVER`. The server itself is the only recipient of `SERVER` type. An identity consists of a UUID, public key, and keygen algorithm name. An attestation is similar to the common IT meaning of 'certificate', it is a digitally signed copy of an identity. Unlike a typical certificate, attestations have an encrypted payload. The encrpyted portion of an attestation includes a chain of trust which consists of other attestations.

For example, every message sent by a member to a server must include the invitation attestation which asserts that they have a right to read and write to that server. The only exception is the server owner, who can produce the `CREATE_COMMUNITY` attestation to demonstrate they have the necessary permission. In that case, the chain of permissions looks like this:

```
MESSAGE <- CREATE_COMMUNITY
```

However, if the user sending the message was invited by the owner, the chain looks like this:

```
MESSAGE <- CREATE_INVITATION <- CREATE_COMMUNITY 
```

Here we see that the creator of the invitation justifies their right to create it by proving they own the server, since their key is listed on the `CREATE_COMMUNITY` certificate.

Sometimes, a justifications requires multiple assertations. Because of this, the chain of trust is really more like a tree of trust...

For example, if the user who created the invite was given permission to do so via a role, then they must prove both that the role was assigned to them and that the necessary permission was assigned to the role. In that case, the chain of trust consists of six attestations from the message itself to the root of trust:

```
MESSAGE <- CREATE_INVITATION (for user) <- ASSIGN_ROLE (to creator of invite) <- CREATE_COMMUNITY (confers all perms to signatory)`
                                        <- ASSIGN_PERMISSION (to the role)    <- CREATE_COMMUNITY

```

In this case, we can see that the owner assigned a role to some user (whoever made the invite) and also assigned the necessary permission to that role - not necessarily in that order. 

If instead the permission and role were assigned by an admin who themself had the permission to do so via a role, the tree grows rapidly:

```
MESSAGE <- CREATE_INVITATION (for user) <- ASSIGN_ROLE (to creator of invite) <- ASSIGN_ROLE (to creator of invite) <- CREATE_COMMUNITY (confers all perms to signatory)`
                                                                              <- ASSIGN_PERMISSION (to the role) <- CREATE_COMMUNITY (confers all perms to signatory)`
                                        <- ASSIGN_PERMISSION (to the role)    <- ASSIGN_ROLE (to creator of invite) <- CREATE_COMMUNITY (confers all perms to signatory)`
                                                                              <- ASSIGN_PERMISSION (to the role) <- CREATE_COMMUNITY (confers all perms to signatory)`
```

#### Attestation Revocation

Obviously there is a substantial problem with this structure, since the rotation of a key or revocation of an attestation breaks the chain of trust. In order to resolve this, revocations have rules for how they affect .

## Attestation Dialects Specification

An attestation's payload is a JSON dialect determined by the attestation type. To specify a dialect, "objects" will be listed and their keys enumerated and explained. Please keep in mind that the type of the attestation is included in the encrypted portion of the message and is invisible to the server. Only the author's and recipients' identities are included in the plaintext portion for routing by the server.

### `CREATE_COMMUNITY`

This attestation creates a new community. This attestation becomes the root of trust for that community, irrevocably conferring all permissions to the signatory.

Valid recipient(s): SERVER

`title` (String, Mandatory) - The display name of the community.
`description` (String, Default "") - A description of the community to be shown to invited users.
`avatar` (Image, Default Null) - An image to represent the community.

### `CREATE_SEGMENT`

Creates a channel segment, which is a collection of channels within a server that require their own invite to read or even be aware of. The segment identifier is a brief string. The identifier "main" is reserved as it refers to the public channels to which access is conferred by the server-level invite.

### `INVITE`

This attestation asserts that a user has a read permissions for a particular channel segment within a community.

Valid recipient(s): MEMBER
