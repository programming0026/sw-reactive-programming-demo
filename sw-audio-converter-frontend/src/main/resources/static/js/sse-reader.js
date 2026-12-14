/**
 * Reads a server-sent events response. The browser's EventSource only supports GET, so a POST
 * response body is parsed by hand.
 *
 * @param {Response} response a fetch response whose body is a text/event-stream
 * @returns {AsyncGenerator<{event: string, data: string}>} the events, in arrival order
 */
export async function* readServerSentEvents(response) {
    const reader = response.body.getReader();
    const decoder = new TextDecoder();
    let buffer = '';

    while (true) {
        const {done, value} = await reader.read();
        if (done) {
            break;
        }
        buffer += decoder.decode(value, {stream: true});

        const blocks = buffer.split(/\r?\n\r?\n/);
        buffer = blocks.pop(); // keeps the incomplete block for the next chunk
        for (const block of blocks) {
            const event = parseBlock(block);
            if (event) {
                yield event;
            }
        }
    }
}

/**
 * Parses one event block made of {@code event:} and {@code data:} lines.
 *
 * @param {string} block the text of one event
 * @returns {{event: string, data: string}|null} the event, or null for comments and empty blocks
 */
function parseBlock(block) {
    let event = 'message';
    const data = [];
    for (const line of block.split(/\r?\n/)) {
        if (line.startsWith('event:')) {
            event = line.slice(6).trim();
        } else if (line.startsWith('data:')) {
            data.push(line.slice(5).trimStart());
        }
    }
    return data.length === 0 ? null : {event, data: data.join('\n')};
}
