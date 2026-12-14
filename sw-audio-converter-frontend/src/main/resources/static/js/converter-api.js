import {readServerSentEvents} from './sse-reader.js';

/** Error reported by the server, with the machine readable code that the page shows. */
export class ConversionError extends Error {
    /**
     * @param {string} errorCode the machine readable code
     * @param {string} message the human readable description
     */
    constructor(errorCode, message) {
        super(message);
        this.errorCode = errorCode;
    }
}

/** Client of the endpoints that this server exposes to the page. */
export class ConverterApi {
    /**
     * Uploads a file and yields the events of its conversion.
     * Aborting the signal closes the connection, which cancels the conversion on the server.
     *
     * @param {File} file the audio file
     * @param {string} format the output format extension
     * @param {AbortSignal} signal cancels the request
     * @returns {AsyncGenerator<{event: string, data: object}>} progress, complete or error events
     */
    async* convert(file, format, signal) {
        const body = new FormData();
        body.append('file', file);

        const response = await fetch(`/api/convert?format=${encodeURIComponent(format)}`, {
            method: 'POST',
            body,
            signal,
            headers: {Accept: 'text/event-stream'},
        });
        if (!response.ok) {
            throw await this.#readError(response);
        }
        for await (const {event, data} of readServerSentEvents(response)) {
            yield {event, data: JSON.parse(data)};
        }
    }

    /**
     * Builds the URL that downloads a converted file.
     *
     * @param {string} token the single-use download token
     * @param {string} fileName the name to give to the file
     * @returns {string} the URL
     */
    downloadUrl(token, fileName) {
        return `/api/download/${encodeURIComponent(token)}?filename=${encodeURIComponent(fileName)}`;
    }

    /**
     * Reads the JSON error body of a failed response.
     *
     * @param {Response} response the failed response
     * @returns {Promise<ConversionError>} the error to throw
     */
    async #readError(response) {
        try {
            const {errorCode, message} = await response.json();
            return new ConversionError(errorCode, message);
        } catch {
            return new ConversionError(`HTTP_${response.status}`, response.statusText);
        }
    }
}
