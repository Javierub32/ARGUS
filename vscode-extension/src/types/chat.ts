export interface CodeReference {
    referenceHitId: string;
    relativePath: string;
    startLine: number | null;
    endLine: number | null;
	navigationId?: string;
}

export interface ChatAnswer {
    answer: string;
    sufficientEvidence: boolean;
    references: CodeReference[];
}

export interface IndexRequest {
    projectRoot: string;
}

export interface AnswerRequest {
    projectRoot: string;
    question: string;
    k: number;
}