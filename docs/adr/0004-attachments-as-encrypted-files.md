# Store attachments as encrypted files, not in the database

Optional image **Attachments** are written as files in app-private storage,
encrypted with AES-GCM using an Android Keystore key, and the database stores
only their reference. Keeping images as blobs inside the SQLCipher database
would make it large and slow to query, back up and vacuum.

## Consequences

Deleting an **Entry** must also delete its files; a startup check removes
files no **Entry** references. No extra crypto library: `javax.crypto` with
the Keystore.
