INSERT INTO document_sequences (doc_type, next_value) SELECT 'INV', 1 WHERE NOT EXISTS (SELECT 1 FROM document_sequences WHERE doc_type = 'INV');
INSERT INTO document_sequences (doc_type, next_value) SELECT 'OR', 1 WHERE NOT EXISTS (SELECT 1 FROM document_sequences WHERE doc_type = 'OR');
