import CryptoJS from "crypto-js";
import { v4 as uuidv4 } from 'uuid';

export function hashAtClient(raw: string, algorithm: string = 'sha256'): string {
  return CryptoJS.SHA256(raw).toString();
}

export function encodeBase64(txt: string): string {
  const word = CryptoJS.enc.Utf8.parse(txt);
  return CryptoJS.enc.Base64.stringify(word)
}

export function decodeBase64(b64Txt: string): string {
  const word = CryptoJS.enc.Base64.parse(b64Txt);
  return  CryptoJS.enc.Utf8.stringify(word);
}

export function uuid(): string {
  return uuidv4()
}

export function randomInt(max: number) {
  return Math.floor(Math.random() * max);
}