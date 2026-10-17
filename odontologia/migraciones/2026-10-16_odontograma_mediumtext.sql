-- El odontograma y el periodontograma se guardan como JSON. Con TEXT (máximo
-- 64 KB) MySQL rechaza el guardado cuando el odontograma tiene muchas marcas:
-- "Data too long for column 'datos_dientes'". MEDIUMTEXT admite hasta 16 MB.
--
-- ddl-auto=update NO cambia el tipo de una columna que ya existe, así que esto
-- hay que aplicarlo a mano: en la base local de cada uno y en la de Railway.

ALTER TABLE odontogramas MODIFY datos_dientes MEDIUMTEXT;
ALTER TABLE periodontogramas MODIFY datos_periodontograma MEDIUMTEXT;
