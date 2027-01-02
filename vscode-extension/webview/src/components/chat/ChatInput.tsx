import { ArrowUp } from 'lucide-react';

interface ChatInputProps {
    value: string;
    setValue: (value: string) => void;
    onSend: (question: string) => void;
    disabled: boolean;
}

export default function ChatInput({value, setValue, onSend, disabled}: ChatInputProps) {

    function handleSubmit() {
        const question = value.trim();

        if (!question || disabled) {
            return;
        }

        onSend(question);
    }

    return (
        <footer className="chat-input">

            <div className="chat-input-container">

                <textarea
                    value={value}
                    rows={1}
                    readOnly={disabled}
                    placeholder="Pregunta sobre tu código..."
                    aria-label="Pregunta para ARGUS"

                    onChange={event => {
                        setValue(event.target.value);
                    }}

                    onKeyDown={event => {
                        if (
                            event.key === 'Enter' &&
                            !event.shiftKey &&
                            !event.nativeEvent.isComposing
                        ) {
                            event.preventDefault();
                            handleSubmit();
                        }
                    }}
                />

                <div className="chat-input-actions">

                    <button
                        type="button"
                        className="send-button"
                        disabled={disabled || !value.trim()}
                        onClick={handleSubmit}
                        aria-label="Enviar pregunta"
                        title="Enviar pregunta"
                    >
                        <ArrowUp size={17} />
                    </button>

                </div>

            </div>
        </footer>
    );
}
