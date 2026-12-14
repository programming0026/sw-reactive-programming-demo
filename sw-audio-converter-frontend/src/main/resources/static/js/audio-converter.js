import {ConversionError, ConverterApi} from './converter-api.js';
import {ConverterView} from './converter-view.js';

/** Statuses of the converter, shown by the view. */
const Status = Object.freeze({
    IDLE: 'idle',
    CONVERTING: 'converting',
    COMPLETED: 'completed',
    FAILED: 'failed',
});

/** Coordinates the user actions, the state of the conversion and the server calls. */
class ConverterController {
    /**
     * @param {HTMLElement} root the element that contains the whole card
     * @param {ConverterApi} api the client of the server endpoints
     */
    constructor(root, api) {
        this.api = api;
        this.view = new ConverterView(root);
        this.maxSize = Number(root.dataset.maxSize);
        this.allowedExtensions = root.dataset.allowedExtensions.split(',');
        this.messages = {
            invalidType: root.dataset.msgInvalidType,
            invalidSize: root.dataset.msgInvalidSize,
            network: root.dataset.msgNetwork,
        };
        this.state = {status: Status.IDLE, file: null, format: null, progress: 0};
        this.abortController = null;

        this.#bindEvents();
        this.#render();
    }

    #bindEvents() {
        const view = this.view;
        view.fileInput.addEventListener('change', () => this.#selectFile(view.fileInput.files[0]));
        view.fileRemove.addEventListener('click', () => this.#clearFile());
        view.formatButtons.forEach(button =>
            button.addEventListener('click', () => this.#selectFormat(button.dataset.format)));
        view.convertButton.addEventListener('click', () => this.#convert());
        view.cancelButton.addEventListener('click', () => this.#cancel());
        view.restartButton.addEventListener('click', () => this.#restart());
        view.retryButton.addEventListener('click', () => this.#retry());

        for (const type of ['dragenter', 'dragover']) {
            view.dropzone.addEventListener(type, event => {
                event.preventDefault();
                view.dropzone.classList.add('is-dragging');
            });
        }
        for (const type of ['dragleave', 'drop']) {
            view.dropzone.addEventListener(type, () => view.dropzone.classList.remove('is-dragging'));
        }
        view.dropzone.addEventListener('drop', event => {
            event.preventDefault();
            this.#selectFile(event.dataTransfer.files[0]);
        });
    }

    #selectFile(file) {
        if (!file) {
            return;
        }
        const extension = ConverterController.#extensionOf(file.name);
        if (!this.allowedExtensions.includes(extension)) {
            this.view.showFormError(this.messages.invalidType);
        } else if (file.size > this.maxSize) {
            this.view.showFormError(this.messages.invalidSize);
        } else {
            this.view.showFormError(null);
            this.state.file = file;
            if (this.state.format === extension) {
                this.state.format = null;
            }
        }
        this.view.fileInput.value = '';
        this.#render();
    }

    #clearFile() {
        this.state.file = null;
        this.#render();
    }

    #selectFormat(format) {
        this.state.format = format;
        this.#render();
    }

    async #convert() {
        const {file, format} = this.state;
        this.abortController = new AbortController();
        this.state.status = Status.CONVERTING;
        this.state.progress = 0;
        this.#render();

        try {
            await this.#consume(this.api.convert(file, format, this.abortController.signal));
        } catch (error) {
            if (error.name !== 'AbortError') {
                this.#fail(error instanceof ConversionError
                    ? error
                    : new ConversionError('NETWORK_ERROR', this.messages.network));
            }
        }
    }

    /**
     * Applies the events of a conversion until it completes or fails.
     *
     * @param {AsyncGenerator<{event: string, data: object}>} events the events from the server
     */
    async #consume(events) {
        let finished = false;
        for await (const {event, data} of events) {
            if (event === 'progress') {
                this.state.progress = data.progress;
                this.#render();
            } else if (event === 'complete') {
                finished = true;
                this.#complete(data);
            } else if (event === 'error') {
                finished = true;
                this.#fail(new ConversionError(data.errorCode, data.message));
            }
        }
        if (!finished) {
            throw new ConversionError('STREAM_INTERRUPTED', this.messages.network);
        }
    }

    #complete({filename, downloadToken}) {
        this.state.status = Status.COMPLETED;
        this.state.file = null;
        this.state.format = null;
        this.view.showCompleted(filename);
        this.#render();
        this.view.startDownload(this.api.downloadUrl(downloadToken, filename), filename);
    }

    #fail(error) {
        this.state.status = Status.FAILED;
        this.view.showFailure(error.errorCode, error.message);
        this.#render();
    }

    #cancel() {
        this.abortController?.abort();
        this.state.status = Status.IDLE;
        this.state.progress = 0;
        this.#render();
    }

    #retry() {
        this.state.status = Status.IDLE;
        this.state.progress = 0;
        this.#render();
    }

    #restart() {
        this.state = {status: Status.IDLE, file: null, format: null, progress: 0};
        this.#render();
    }

    #render() {
        const sourceExtension = this.state.file
            ? ConverterController.#extensionOf(this.state.file.name)
            : null;
        this.view.render(this.state, format => format === sourceExtension);
    }

    static #extensionOf(fileName) {
        const dot = fileName.lastIndexOf('.');
        return dot < 0 ? '' : fileName.slice(dot + 1).toLowerCase();
    }
}

new ConverterController(document.getElementById('app'), new ConverterApi());
