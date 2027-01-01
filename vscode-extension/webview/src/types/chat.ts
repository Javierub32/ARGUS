export type MessageRole = 'user' | 'assistant';

export type MessageState = 'correct' | 'error';

//Todo: Delete error if not used
export type ChatStatus = 'idle' | 'loading' | 'error'; 

export interface CodeReference {
    referenceHitId: string;
    relativePath: string;
    startLine: number | null;
    endLine: number | null;
}

export interface ChatAnswer {
    answer: string;
    sufficientEvidence: boolean;
    references: CodeReference[];
}

export interface ChatMessage {
    id: string;
    role: MessageRole;
    content: string;
    references?: CodeReference[];
    sufficientEvidence?: boolean;
	messageState?: MessageState;
}