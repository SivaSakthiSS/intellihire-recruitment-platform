-- Seed canonical skills and approved synonyms (preserving distinct technologies)

INSERT INTO skills (canonical_name, category, description) VALUES
    ('Java Programming', 'Programming Language', 'Core Java, OOP, collections, concurrency, JVM'),
    ('Python', 'Programming Language', 'Python programming language'),
    ('JavaScript', 'Programming Language', 'JavaScript (ES6+) for web and server development'),
    ('TypeScript', 'Programming Language', 'Typed superset of JavaScript'),
    ('Spring Boot Framework', 'Backend Framework', 'Spring Boot microservices and REST application framework'),
    ('Spring Security', 'Security', 'Authentication, authorization, OAuth2, JWT in Spring'),
    ('Hibernate ORM', 'Persistence', 'JPA / Hibernate object-relational mapping'),
    ('Relational Database', 'Database', 'SQL and relational database design'),
    ('MySQL', 'Database', 'MySQL 8 relational database'),
    ('PostgreSQL', 'Database', 'PostgreSQL relational database'),
    ('RESTful Web Services', 'Architecture', 'REST API design, HTTP semantics, JSON'),
    ('Apache Lucene', 'Search & IR', 'Full-text indexing, TF-IDF, BM25 retrieval'),
    ('Apache OpenNLP', 'AI & NLP', 'Natural language tokenization, sentence detection, NER'),
    ('Machine Learning', 'AI & NLP', 'Supervised/unsupervised ML modeling and evaluation'),
    ('HTML5', 'Frontend', 'Semantic HTML5 markup'),
    ('CSS3', 'Frontend', 'Modern CSS3 layout and responsive styling'),
    ('Bootstrap', 'Frontend', 'Bootstrap 5 UI component framework'),
    ('React', 'Frontend', 'React component-based UI library'),
    ('Docker', 'DevOps', 'Containerization with Docker'),
    ('Git', 'Tools', 'Version control with Git and GitHub'),
    ('Apache Maven', 'Build Tool', 'Java build and dependency management');

INSERT INTO skill_synonyms (skill_id, synonym)
SELECT id, 'Java' FROM skills WHERE canonical_name = 'Java Programming'
UNION ALL
SELECT id, 'Core Java' FROM skills WHERE canonical_name = 'Java Programming'
UNION ALL
SELECT id, 'Java 21' FROM skills WHERE canonical_name = 'Java Programming'
UNION ALL
SELECT id, 'Spring Boot' FROM skills WHERE canonical_name = 'Spring Boot Framework'
UNION ALL
SELECT id, 'SpringBoot' FROM skills WHERE canonical_name = 'Spring Boot Framework'
UNION ALL
SELECT id, 'Hibernate' FROM skills WHERE canonical_name = 'Hibernate ORM'
UNION ALL
SELECT id, 'JPA' FROM skills WHERE canonical_name = 'Hibernate ORM'
UNION ALL
SELECT id, 'SQL' FROM skills WHERE canonical_name = 'Relational Database'
UNION ALL
SELECT id, 'MySQL 8' FROM skills WHERE canonical_name = 'MySQL'
UNION ALL
SELECT id, 'Postgres' FROM skills WHERE canonical_name = 'PostgreSQL'
UNION ALL
SELECT id, 'REST API' FROM skills WHERE canonical_name = 'RESTful Web Services'
UNION ALL
SELECT id, 'RESTful API' FROM skills WHERE canonical_name = 'RESTful Web Services'
UNION ALL
SELECT id, 'Lucene' FROM skills WHERE canonical_name = 'Apache Lucene'
UNION ALL
SELECT id, 'OpenNLP' FROM skills WHERE canonical_name = 'Apache OpenNLP'
UNION ALL
SELECT id, 'NLP' FROM skills WHERE canonical_name = 'Apache OpenNLP'
UNION ALL
SELECT id, 'ML' FROM skills WHERE canonical_name = 'Machine Learning'
UNION ALL
SELECT id, 'JS' FROM skills WHERE canonical_name = 'JavaScript'
UNION ALL
SELECT id, 'TS' FROM skills WHERE canonical_name = 'TypeScript'
UNION ALL
SELECT id, 'HTML' FROM skills WHERE canonical_name = 'HTML5'
UNION ALL
SELECT id, 'CSS' FROM skills WHERE canonical_name = 'CSS3'
UNION ALL
SELECT id, 'Bootstrap 5' FROM skills WHERE canonical_name = 'Bootstrap'
UNION ALL
SELECT id, 'ReactJS' FROM skills WHERE canonical_name = 'React'
UNION ALL
SELECT id, 'Maven' FROM skills WHERE canonical_name = 'Apache Maven'
UNION ALL
SELECT id, 'GitHub' FROM skills WHERE canonical_name = 'Git';
