/** 문서 작성·수정 양식의 속성. 새 문서를 작성할 때는 initialData가 없다. */
export interface DocumentFormProps<T> {
    initialData?: T | null;
    onSaved?: (savedDocument: T) => void;
    onCancel?: () => void;
}
