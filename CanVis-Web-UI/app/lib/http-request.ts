import {FileUpload, FileUploadHandler, parseFormData} from "@mjackson/form-data-parser";
import {MultipartParserOptions} from "@mjackson/multipart-parser";
import {decodeBase64} from "app/lib/crypto-client";

type FileData = {
  fileName: string
  type: string
  content: string
}

type RequestFormData = {
  [key: string]: string | FileData
}

const parseUrl = (url: string) => {

  const theUrl = new URL(url);
  const protocol = theUrl.protocol;
  const hostname = theUrl.hostname;
  const port = theUrl.port;
  const path = theUrl.pathname;
  const search = theUrl.search;

  const searchParams = theUrl.searchParams;
  const queries: {[key:string]: string} = {};

  for (const [key, value] of searchParams) {
    queries[key] = value;
  }

  let actionInUrl: string = queries["action"]?.toString() || ""
  return { protocol, hostname, port, path, search, queries, actionInUrl };
}

const parseHeaders = (headers: Headers) => {

  const userAgent = headers.get("user-agent") as string;
  const accept = headers.get("accept") as string;
  const acceptLanguage = headers.get("accept-language") as string;
  const host = headers.get("host") as string;
  const cookie = headers.get("Cookie");
  const contentType = headers.get("content-type");

  return { host, userAgent, accept, acceptLanguage, cookie, contentType }
}

const parseRequest = async (request: Request) => {

  const { protocol, hostname, port, path, search, queries, actionInUrl } = parseUrl(request.url);
  const { host, userAgent, accept, acceptLanguage, cookie, contentType } = parseHeaders(request.headers);
  const { formData } = await parseRequestBody(contentType || "", request);
  const action = formData.get("action")?.toString() || actionInUrl

  return  { protocol, hostname, port, path, search, queries, action, host, userAgent, accept, acceptLanguage, cookie, contentType, formData }
}

const parseRequestBody = async (contentType: string, request: Request)=> {

  const invalidContentType = !contentType
    || ! (contentType.startsWith("multipart/form-data") || contentType.startsWith("application/x-www-form-urlencoded"))

  let formData = new FormData();
  if (invalidContentType) {
    return { formData };
  }

  const twoMb = 2 * Math.pow(2, 20);
  const parserOptions: MultipartParserOptions = {
    maxFileSize: twoMb
  }

  const fileUploadHandler: FileUploadHandler = async (file: FileUpload) => {
    formData.append(file.fieldName || "file", file);
  };

  if( contentType.startsWith("multipart/form-data") ) {
    formData = await parseFormData ( request, parserOptions);
    formData.forEach((data, key) => console.info(" 0000 DATA => ", key, data));
  } else {
    formData = await request.formData();
  }

  return  { formData };
}

const parseClientEvnField = (env: string) => {

  const all: { [key: string]: string } = {}
  if(env) {
    decodeBase64(env).split(", ").map(elem => elem.split("=")).forEach(elem => {
      if(elem[0] && elem[1]) { all[elem[0]] = elem[1] }
    });
  }
  const clientIp = all['clientIp'] || ''
  return { clientIp }
}

let captureIpCount = 0;
let stopCaptureIp = false;
const captureClientIp = (setClientIp: (ip: string) => void) => {
  if(stopCaptureIp) setClientIp("")
  else {
    fetch("https://api.ipify.org")
      .then(response => response.text()).then(setClientIp)
      .catch((error) => {
        captureIpCount ++
        if ( captureIpCount > 1 ) stopCaptureIp = true
      });
  }
}

const parseClassNames = (...classes: string[]) => {
  return classes.filter(Boolean).join(' ')
}

const parseToHumanReadable = (text: string) => {
  const tks = text.split(/[\s._-]+/)
    .map(tk => tk.at(0)?.toUpperCase() + tk.substring(1).toLowerCase())
  return tks.join(" ");
}

export { parseUrl, parseRequest, captureClientIp, parseClassNames, parseClientEvnField, parseToHumanReadable }