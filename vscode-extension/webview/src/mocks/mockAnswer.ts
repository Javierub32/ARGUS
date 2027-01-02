import type { ChatAnswer } from '../types/chat';

export async function getMockAnswer(
    question: string
): Promise<ChatAnswer> {

    await new Promise<void>(resolve => {
        setTimeout(resolve, 1500);
    });

    const normalizedQuestion = question.toLowerCase();

    if (normalizedQuestion.includes('error')) {
        throw new Error(
            'No se ha podido generar la respuesta.'
        );
    }

    if (normalizedQuestion.includes('sin contexto')) {
        return {
            answer: 'No he encontrado información suficiente '
                + 'en el proyecto para responder a esta pregunta.',
            sufficientEvidence: false,
            references: []
        };
    }

    return {
        answer: [
            'La **búsqueda semántica** de ARGUS utiliza embeddings',
            'para localizar fragmentos de código relevantes.',
            '',
            'El proceso consta de tres etapas:',
            '',
            '1. Generación del embedding de la pregunta.',
            '2. Búsqueda vectorial mediante Lucene.',
            '3. Recuperación de los fragmentos más relevantes.',
            '',
            '### Ejemplo de código',
            '',
            '```java',
            'List<SearchHit> results =',
            '    searchService.search(question, 5);',
            '```',
            '',
            'Finalmente, ARGUS utiliza estos fragmentos',
            'como contexto para generar la respuesta.'
        ].join('\n'),

        sufficientEvidence: true,

        references: [
            {
                referenceHitId: 'R1',
                relativePath: 'src/services/SearchService.java',
                startLine: 25,
                endLine: 48
            },
            {
                referenceHitId: 'R2',
                relativePath: 'src/services/EmbeddingService.java',
                startLine: 12,
                endLine: 32
            }
        ]
    };
}