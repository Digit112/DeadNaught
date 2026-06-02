# DeadNaught

An open-source, end-to-end encrypted, high-capacity, featureful group chat.

## Privacy and Security

DeadNaught is an open-source client-server pair. The server is zero-knowledge, meaning it cannot read the contents of anything being transmitted through it. While knowing nothing of the contents of its messages, it also serves to protect its members from each other by acting as a proxy to prevent anything other than the content of anonymous messages from passing between clients. A server can be host to many *communities*, each of which is a collection of channels.

DeadNaught uses a hierarchical PKI system to facilitate administration and role-based access control for fine-grained permissions.

## Implementation Basics

### DNProto

The following is a description of DNProto, a distributed access control system that allows permissions to be enforced between parties in a community without the central server being aware of what members have which permissions. This is achieved using a DAG whose nodes are referred to as "attestations", each asserting the validity of its successors. Each attestation is cryptographically signed by its author and cites its predescessors as proof of its validity.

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

Private key exchange (PKE) is necessary whenever a shared key is to be redacted from an individual. Both roles and communities have shared keys, so both kicking a member and removing a role can trigger PKE.

### Identities and Attestations

There are five kinds of identities: `MEMBER`, `ROLE`, `STRATUM`, `COMMUNITY`, and `SERVER`. The server itself is the only recipient of `SERVER` type. An identity consists of a UUID, public key, and keygen algorithm name. An identity may be paired with an encrypted symmetric key An attestation is similar to the common IT meaning of 'certificate', it is a digitally signed copy of an identity. Unlike a typical certificate, attestations have an encrypted payload. The attestation includes a chain of trust which consists of other attestations.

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

#### Attestation Replacement

An attestation can be replaced by its authorizing party - which is not necessarily the author - or by the authorizing party of any of its dependencies. The date of creation must be updated to the present time. If the asserters on the original asser4tation have expired and cannot be replaced by new ones, the replacement does not proceed and the original attestation stands unchanged.

#### Attestation Revocation

Attestation revocations are performed by updating the subject attestation with a newer version that has a revocation date in the past. An attestation may be revoked by its author OR by the author of ANY attestations which the subject depends upon.

The server will reject new attestations which claim dependency upon expired or revoked attestations. The server may also invalidate existing attestations which depend upon others that have been retroactively revoked. Since attestations are generally non-destructive, the effect is a "rollback" of some data to the stated time of revocation.

For example, imagine I assign an admin role to Alice who then assigns a moderator role to Bob. There are two attestations in place, the latter depending upon the former.

I can fully revoke Alice's administrative permissions by setting the date of revocation to be before the date of creation. In that case, I also revoke Bob's privileges since Alice's privileges are now seen as having been invalid at the time she utilized them. If I later reinstate Alice by setting the date of revocation to some time in the future, Bob will actually regain his moderator privileges. If I instead reinstate Alice by using a completely new attestation, then Bob will NOT (automatically) regain his privileges - the attestation assigning the moderator role still depends on the older, revoked attestation assigning the admin role.

Alternatively, I can revoke Alice's admin permissions by setting the date of revocation to the present time. In this case, Bob will retain his status since the Alice's privileges will be seen as having been valid at the time Bob's permissions were assigned.

Attestation revocation may also cause other attestations to be rolled back to earlier versions, which can invalidate chains of trust in ways undetectable by the server. The client, on the other hand, could use its internal model of decrypted attestations to obtain a detailed overview of the consequences of a revocation.

Certain actions are destructive and can't be undone after a simple revocation. The most important is inviting new users. An invitation can certainly be revoked since, after all, it is an attestation. However, after it has been accepted, the community's private keys cannot be un-shared. Such a revocation immediately invalidates the user's permissions, possibly retroactively depending on the specified date of revocation. The server will no longer send them any updates on channel contents. By default, a server will also initiate a key rotation under these circumstances to prevent the uninvited individual from decrypting any messages which they might come to possess by other means.

The other main destructive permission is retention policy editing, since an individual with this right can adjust the retention policy to permanently delete information.

### Attestation DAG Rectification

In DNProto, rectification refers to the process of validating the integrity of the attestation DAG and correcting errors. The most complex form of rectifcation occurs in the case of a retroactive revocation, which could cause other attestations to be invalidated or rolled back to earlier versions. Rectification occurs any time an attestation is updated or created.

### Analytical DOS Prevention

THe single largest DNProto vulnerability is DOS attacks which work by triggering expensive DAG rectifications or simply by flooding messages into the server. In order to help prevent this, the server tracks a timestamp of the reciept of attestations (this also prevents users from forging the date of creation on them). The clients inform the server when they receive an invalid attestation, allowing for a measure of the trustworthiness of client identities. The server may also track IP addresses or hashes in order to implement DOS protection, although there is a certain tradeoff of security here.

### Security Modes

DNProto contains three security modes, the difference being the quantity and nature of information which is available to the server. In all modes, the content of messages, attachments, channel names and member nicknames are end-to-end encrypted along with all other text content such as community and channel names, image alt text, and role names.

#### Opaque

The server can see the communities and roles, and the memberships of communities. Through traffic analysis, it could reasonably deduce broad relationships such as which users are administrators. The server maintains a database of attestations and their creation dates but cannot see their expiration or revocation dates, or the DAG they form.

The server essentially acts as a pure proxy. It can't reject messages on its own and relies on its clients to validate all attestations and structure. It cannot perform DAG rectification, and must contend with the knowledge that previously-valid attestations may become invalid without warning. The server retains knowledge of the time and date of receipt of attestations so that 

#### Semi-Transparent

In addition to what an Opaque server sees, a semi-transparent server can see the revocation and expiration dates on attestations, and the attestations which justify each other. It can therefore perform rudimentary DAG rectification and retroactive revocation based. The server still relies on client-side validation since it cannot see the payloads of attestations.

#### Transparent

In addition to what a Semi-Transparent server sees, a transparent server can see the complete role and permission assignments of members. This is because the server rejects any attestation whose citations' payloads cannot be read by the server. This means that, for example, messages are still encrypted since they will never be needed to justify further attestations. Permissions and role assignments, on the other hand, must be sent such the server an see their contents if they are to be used later.

#### Multiattestation

If multiple suitably authorized individuals assign moderator permissions to a particular individual, that individual may choose to - and by default, will - list BOTH attestations in justification of whatever actions they may take in their capacity as a moderator. Since either of the two is sufficient to justify such actions, they BOTH must be revoked in order to remove the moderator permisions from that individual. The following solutions exist:

1. Simply agree. If both individuals revoke their attestations, the user will lose their privileges. This might take additional time, but the moderator can't do lasting damage in that time since a moderator does not have destructive permissions.
2. Escalate. A higher power, perhaps the owner, can revoke both attestations since they both ultimately depend on the owner's `CREATE_COMMUNITY` attestation.
3. Role-based access control. Instead of assigning permissions to members, assign roles to them according to their authority. The members will only be able to create administrative attestations using the shared key of the role, and therefore can all revoke one anothers' attestations. Although the stratum serves as the authority on the attestation, the user themselves still needs to sign it as the author for auditing purposes.

## Attesttion Format Specification

An attestation contains a plaintext header and encrypted body. Note that the "plaintext" portion is so-called since it is visible to the server, but that it is, of course, nonetheless encapsulated in a secure tunnel for transport.

The plaintext portion includes the recipients of the message, the time of creation, expiration, and revocation*, and a list of GUIDs of attestations that justify this attestation.

The encrypted portion includes the author, authorizing party, attestation type, attestation body, and the author's signature of the whole attestation including both the header and unecrypted body.

*Note that the difference between expiration and revocation is purely semantic, the lesser of the two values is taken to be the time after which the certificate is invalid.

## Attestation Dialects Specification

An attestation's payload is a JSON dialect determined by the attestation type. To specify a dialect, "objects" will be listed and their keys enumerated and explained. Please keep in mind that the type of the attestation is included in the encrypted portion of the message and is invisible to the server. Only the author's and recipients' identities are included in the plaintext portion for routing by the server.

### `CREATE_COMMUNITY`

This attestation creates a new community. This attestation becomes the root of trust for that community, irrevocably conferring all permissions to the signatory.

Valid recipient(s): SERVER

`title` (String, Mandatory) - The display name of the community.
`description` (String, Default "") - A description of the community to be shown to invited users.
`avatar` (Image, Default Null) - An image to represent the community.

### `CREATE_CHANNEL`

Creates a channel.

### `CREATE_ROLE`

Creates a role. Each role has a private key which is shared among its members, and used to sign attestations as an authorizing authority for which the member's identities are insufficient on their own. The author cites, as justification, the attestation which granted them the authorizing role. Due to this citation, the server can block the attestations of users whose role assignments are expired or revoked, even if their authors are in possession of the role's private key. At the same time, members of a role can revoke one another's attestations since they possess the shared key for the authorizing party.

`title` (String, Mandatory) - The display name of the role.
`description` (String, Default "") - A description of this role.
`color` (Color, Default null) - Color conferred by this role to its members.

### `INVITE`

This attestation asserts that a user has a read permissions for a particular channel segment within a community.

Valid recipient(s): MEMBER

### `ASSIGN_PERMISSION`

Assigns a permission to a member or role. A permission is always sent with a community-wide key so that all community members are in agreement about the permissions structure.

Valid recipient(s): COMMUNITY

`recipient` (Identity, Mandatory) - The recipient of the permission.

### `CREATE_MESSAGE`

Creates a new message.

`text` (String, Mandatory)
