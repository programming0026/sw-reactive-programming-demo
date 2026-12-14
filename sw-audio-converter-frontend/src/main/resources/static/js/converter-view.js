/** Reads and writes the DOM of the converter card. It holds no business logic. */
export class ConverterView {
    /** @param {HTMLElement} root the element that contains the whole card */
    constructor(root) {
        this.root = root;
        this.panels = {
            form: this.#panel('form'),
            completed: this.#panel('completed'),
            failed: this.#panel('failed'),
        };
        this.formError = this.#role('form-error');
        this.dropzone = this.#role('dropzone');
        this.fileInput = this.#role('file-input');
        this.fileCard = this.#role('file-card');
        this.fileName = this.#role('file-name');
        this.fileSize = this.#role('file-size');
        this.fileRemove = this.#role('file-remove');
        this.formatButtons = [...this.#role('formats').querySelectorAll('[data-format]')];
        this.convertButton = this.#role('convert');
        this.progress = this.#role('progress');
        this.progressValue = this.#role('progress-value');
        this.progressTrack = this.#role('progress-track');
        this.progressBar = this.#role('progress-bar');
        this.cancelButton = this.#role('cancel');
        this.resultName = this.#role('result-name');
        this.errorText = this.#role('error-text');
        this.errorCode = this.#role('error-code');
        this.errorCodeTemplate = this.errorCode.dataset.label;
        this.restartButton = this.#role('restart');
        this.retryButton = this.#role('retry');
    }

    /**
     * Draws the card for a given state.
     *
     * @param {{status: string, file: File|null, format: string|null, progress: number}} state
     * @param {function(string): boolean} isSourceFormat tells whether a format is the one of the file
     */
    render(state, isSourceFormat) {
        const converting = state.status === 'converting';
        this.panels.form.hidden = state.status === 'completed' || state.status === 'failed';
        this.panels.completed.hidden = state.status !== 'completed';
        this.panels.failed.hidden = state.status !== 'failed';

        this.dropzone.hidden = state.file !== null;
        this.fileCard.hidden = state.file === null;
        this.fileRemove.hidden = converting;
        if (state.file) {
            this.fileName.textContent = state.file.name;
            this.fileSize.textContent = ConverterView.formatSize(state.file.size);
        }

        for (const button of this.formatButtons) {
            const active = button.dataset.format === state.format;
            button.classList.toggle('is-active', active);
            button.setAttribute('aria-pressed', String(active));
            button.disabled = converting || isSourceFormat(button.dataset.format);
        }

        this.convertButton.hidden = converting;
        this.convertButton.disabled = state.file === null || state.format === null;
        this.progress.hidden = !converting;
        this.#renderProgress(state.progress);
    }

    /**
     * Shows or clears the validation message of the form.
     *
     * @param {string|null} message the text to show, or null to hide it
     */
    showFormError(message) {
        this.formError.textContent = message ?? '';
        this.formError.hidden = message === null;
    }

    /** @param {string} fileName the name of the converted file */
    showCompleted(fileName) {
        this.resultName.textContent = fileName;
    }

    /**
     * @param {string} code the machine readable error code
     * @param {string} message the human readable description
     */
    showFailure(code, message) {
        this.errorText.textContent = message;
        this.errorCode.textContent = this.errorCodeTemplate.replace('{code}', code);
    }

    /**
     * Starts the download of a file without leaving the page.
     *
     * @param {string} url the download URL
     * @param {string} fileName the name to give to the file
     */
    startDownload(url, fileName) {
        const link = document.createElement('a');
        link.href = url;
        link.download = fileName;
        document.body.append(link);
        link.click();
        link.remove();
    }

    /**
     * Formats a size in bytes for display.
     *
     * @param {number} bytes the size
     * @returns {string} for example "40.4 MB"
     */
    static formatSize(bytes) {
        const units = ['B', 'KB', 'MB', 'GB'];
        let value = bytes;
        let unit = 0;
        while (value >= 1024 && unit < units.length - 1) {
            value /= 1024;
            unit++;
        }
        return unit === 0 ? `${bytes} B` : `${value.toFixed(1)} ${units[unit]}`;
    }

    #renderProgress(progress) {
        const percentage = Math.round(progress);
        this.progressValue.textContent = `${percentage}%`;
        this.progressBar.style.width = `${percentage}%`;
        this.progressTrack.setAttribute('aria-valuenow', String(percentage));
    }

    #panel(name) {
        return this.root.querySelector(`[data-panel="${name}"]`);
    }

    #role(name) {
        return this.root.querySelector(`[data-role="${name}"]`);
    }
}
