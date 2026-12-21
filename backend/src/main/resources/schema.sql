CREATE TABLE IF NOT EXISTS Application(
    id UUID PRIMARY KEY,
    path VARCHAR NOT NULL UNIQUE,
    product_name VARCHAR,
    tracked BOOLEAN
);

CREATE TABLE IF NOT EXISTS Category(
    id UUID PRIMARY KEY,
    name VARCHAR NOT NULL UNIQUE,
    colour VARCHAR,
    deleted_at TIMESTAMP WITH TIME ZONE
);

CREATE TABLE IF NOT EXISTS ApplicationHasCategory(
    id UUID PRIMARY KEY,
    application_id UUID NOT NULL,
    category_id UUID NOT NULL,
    deleted_at TIMESTAMP WITH TIME ZONE,
    UNIQUE (application_id, category_id),
    FOREIGN KEY (application_id) REFERENCES Application(id)
        ON DELETE CASCADE
        ON UPDATE CASCADE,
    FOREIGN KEY (category_id) REFERENCES Category(id)
        ON DELETE CASCADE
        ON UPDATE CASCADE
);

CREATE TABLE IF NOT EXISTS ApplicationCategoryUsage(
    id UUID PRIMARY KEY,
    application_category_id UUID NOT NULL,
    start_time TIMESTAMP WITH TIME ZONE NOT NULL,
    end_time TIMESTAMP WITH TIME ZONE NOT NULL,
    UNIQUE (application_category_id, start_time),
    FOREIGN KEY (application_category_id) REFERENCES ApplicationHasCategory(id)
        ON DELETE CASCADE
        ON UPDATE CASCADE
);