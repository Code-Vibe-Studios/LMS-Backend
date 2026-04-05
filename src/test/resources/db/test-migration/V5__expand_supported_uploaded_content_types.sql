ALTER TABLE course_contents DROP CONSTRAINT chk_course_contents_type;

UPDATE course_contents
SET content_type = 'DOCUMENT'
WHERE content_type = 'PDF';

UPDATE course_contents
SET content_type = 'OTHER'
WHERE content_type = 'LINK';

ALTER TABLE course_contents
    ADD CONSTRAINT chk_course_contents_type
        CHECK (content_type IN ('VIDEO', 'IMAGE', 'DOCUMENT', 'OTHER'));
