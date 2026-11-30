# Wicket Blob Download Caching Specification

## Purpose

Define the HTTP caching behaviour of blob and clob downloads served by the Wicket viewer and the PDF.js extension, so that a download always delivers the content of the object it was clicked on, never a browser-cached response for a different object.

## Requirements

### Requirement: Blob property downloads are not cacheable
When a user downloads the value of a blob property with the Wicket viewer's blob panel (regular or compact frame), the response SHALL disable HTTP caching: `Cache-Control` includes `no-store`, with no positive `max-age`. The response SHALL keep the blob's MIME type as `Content-Type` and SHALL be an attachment named after the blob.

#### Scenario: Download a blob property
- **WHEN** the user clicks the download link of a blob property whose value is `invoice.pdf` (`application/pdf`)
- **THEN** the response has `Content-Type: application/pdf`
- **AND** a `Content-Disposition` of `attachment` with filename `invoice.pdf`
- **AND** a `Cache-Control` header that includes `no-store` and has no positive `max-age`

#### Scenario: Download a blob property from a table
- **WHEN** the user clicks the download link of a blob property shown in a collection table (compact frame)
- **THEN** the response's `Cache-Control` header includes `no-store` and has no positive `max-age`

### Requirement: Clob property downloads are not cacheable
When a user downloads the value of a clob property with the Wicket viewer's clob panel, the response SHALL disable HTTP caching in the same way as blob downloads.

#### Scenario: Download a clob property
- **WHEN** the user clicks the download link of a clob property
- **THEN** the response's `Cache-Control` header includes `no-store` and has no positive `max-age`

### Requirement: PDF.js viewer downloads are not cacheable
The download links of the PDF.js viewer (the toolbar download button of the regular frame, and the download link of the compact frame) SHALL return responses with HTTP caching disabled. The PDF.js inline document URL SHALL continue to return responses with caching disabled.

#### Scenario: Download from the PDF.js toolbar
- **WHEN** the user clicks the download button in the PDF.js viewer toolbar of a `@PdfJsViewer` blob property
- **THEN** the response's `Cache-Control` header includes `no-store` and has no positive `max-age`
- **AND** the response is an attachment named after the blob

#### Scenario: Inline PDF.js document fetch
- **WHEN** the PDF.js viewer fetches the document it displays inline
- **THEN** the response's `Cache-Control` header includes `no-store`

### Requirement: A download delivers the current object's content
A download link SHALL deliver the content of the property on the page where it was clicked, even if the same browser earlier downloaded a different object's file from a link with the same component path in an earlier session.

#### Scenario: Same component path, new session
- **WHEN** in session A the user downloads invoice X's PDF from an invoice page, then signs in again (session B) and opens invoice Y's page, which has the same layout, and clicks its download link
- **THEN** the file delivered is invoice Y's PDF, served by the server and not taken from the browser cache

