import { getStorage } from "firebase-admin/storage";

/** The default bucket of the project: on the emulators, the one of the demo project. */
export function bucket() {
  return getStorage().bucket();
}

/** Deletes a file of the bucket; one already gone is no error. */
export async function deleteFile(path: string): Promise<void> {
  await bucket().file(path).delete({ ignoreNotFound: true });
}
