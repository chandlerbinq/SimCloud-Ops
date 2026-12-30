-- 启用 pgvector 扩展，用于生产环境排障 SOP 知识库向量检索
CREATE EXTENSION IF NOT EXISTS vector;

-- 预留 pgvector 向量索引示例表（与 JPA 实体 sop_knowledge_chunk 对应，生产可迁移至向量列）
-- CREATE INDEX IF NOT EXISTS idx_sop_embedding ON sop_knowledge_chunk USING ivfflat (embedding vector_cosine_ops) WITH (lists = 50);
