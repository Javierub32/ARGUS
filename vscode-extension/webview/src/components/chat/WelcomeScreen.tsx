interface WelcomeScreenProps {
    onSelect: (question: string) => void;
}

const suggestions = [
    '¿Cómo se estructura el proyecto?',
    '¿Cuál es el punto de entrada?',
    '¿Qué tecnologías utiliza el proyecto?'
];

export default function WelcomeScreen({ onSelect }: WelcomeScreenProps) {

    return (
        <section className="welcome-screen">

            <span className="argus-logo" aria-hidden="true" />

            <h1>ARGUS</h1>

            <p>Explora y comprende tu código.</p>

            <div className="suggestions">

                {suggestions.map(question => (
                    <button
                        key={question}
                        type="button"
                        className="suggestion"
                        onClick={() => onSelect(question)}
                    >
                        {question}
                    </button>

                ))}

            </div>

        </section>
    );
}