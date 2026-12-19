DROP FUNCTION IF EXISTS REPLACE_DATA_TYPE
/
CREATE FUNCTION REPLACE_DATA_TYPE (p_generic_datatype varchar(50)) 
       RETURNS varchar(50) 
BEGIN
    IF (INSTR(p_generic_datatype, 'INTEGER') > 0) THEN
    	RETURN p_generic_datatype;
    ELSEIF (INSTR(p_generic_datatype, 'LONG') > 0) THEN
    	RETURN REPLACE(p_generic_datatype, 'LONG', 'BIGINT(20)');
    ELSEIF (INSTR(p_generic_datatype, 'BOOLEAN') > 0) THEN
    	RETURN REPLACE(p_generic_datatype, 'BOOLEAN', 'TINYINT(1)');
	ELSEIF (p_generic_datatype = 'LARGESCALEDECIMAL') THEN
    	RETURN 'DECIMAL(38,30)';
    ELSEIF (p_generic_datatype = 'DECIMAL') THEN
    	RETURN 'DECIMAL(20,9)';
    ELSEIF (INSTR(p_generic_datatype, 'VARCHAR') > 0) THEN
    	RETURN p_generic_datatype;
    ELSEIF (INSTR(p_generic_datatype, 'CHAR') > 0) THEN
    	RETURN p_generic_datatype;
    ELSEIF (INSTR(p_generic_datatype, 'TEXT') > 0) THEN
    	RETURN p_generic_datatype;
    ELSEIF (INSTR(p_generic_datatype, 'CLOB') > 0) THEN
    	RETURN REPLACE(p_generic_datatype, 'CLOB', 'LONGTEXT');
    ELSEIF (INSTR(p_generic_datatype, 'BLOB') > 0) THEN
    	RETURN REPLACE(p_generic_datatype, 'BLOB', 'LONGBLOB');
    ELSEIF (INSTR(p_generic_datatype, 'DATETIME') > 0) THEN
    	RETURN REPLACE(p_generic_datatype, 'DATETIME', 'DATETIME(6)');
    ELSEIF (INSTR(p_generic_datatype, 'PROPERTIES') > 0) THEN
    	RETURN REPLACE(p_generic_datatype, 'PROPERTIES', 'VARCHAR(4000)');
    ELSE
    	RETURN 'UNEXPECTED DATA TYPE: '|| p_generic_datatype;
    END IF;
END;
/