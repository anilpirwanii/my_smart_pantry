/**
 * Import function triggers from their respective submodules:
 *
 * const {onCall} = require("firebase-functions/v2/https");
 * const {onDocumentWritten} = require("firebase-functions/v2/firestore");
 *
 * See a full list of supported triggers at https://firebase.google.com/docs/functions
 */

const {setGlobalOptions} = require("firebase-functions");
const {onRequest} = require("firebase-functions/https");
const {DocumentProcessorServiceClient} = require("@google-cloud/documentai").v1;
const PROJECT_ID = "my-smart-pantry-836b0";      // e.g. "mysmartpantry-12345"
const LOCATION = "us";                         // exactly the location shown
const PROCESSOR_ID = "10f060f64fe5e9a2";       // NOT "receipt-processor"

setGlobalOptions({maxInstances: 10});

const client = new DocumentProcessorServiceClient();

/**
 * HTTP function: POST /parseReceipt
 * Body: { "imageBase64": "<base64-encoded JPEG or PNG>" }
 */
exports.parseReceipt = onRequest(async (req, res) => {
  // --- Simple CORS ---
  res.set("Access-Control-Allow-Origin", "*");
  res.set("Access-Control-Allow-Headers", "Content-Type");
  if (req.method === "OPTIONS") {
    res.status(204).send("");
    return;
  }

  if (req.method !== "POST") {
    res.status(405).send("Use POST");
    return;
  }

  const imageBase64 = req.body.imageBase64;
  if (!imageBase64) {
    res.status(400).send("Missing imageBase64 in request body");
    return;
  }

  try {
    const name =
      `projects/${PROJECT_ID}/locations/${LOCATION}/processors/${PROCESSOR_ID}`;

    const request = {
      name,
      rawDocument: {
        content: imageBase64,
        mimeType: "image/jpeg", // change to image/png if you send PNG
      },
    };

    const [result] = await client.processDocument(request);
    const document = result.document;

    // For now just return the full Document JSON
    res.json(document);
  } catch (err) {
    console.error("Document AI error:", err);
    res.status(500).send(`Document AI error: ${err.message || err}`);
  }
});