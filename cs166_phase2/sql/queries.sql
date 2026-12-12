SELECT DISTINCT pid
FROM Catalog
WHERE cost < 10;

SELECT DISTINCT Parts.pname
FROM Parts
JOIN Catalog ON Parts.pid = Catalog.pid
WHERE Catalog.cost < 10;

SELECT DISTINCT Suppliers.address
FROM Suppliers
JOIN Catalog ON Suppliers.sid = Catalog.sid
JOIN Parts ON Catalog.pid = Parts.pid
WHERE Parts.pname = 'Fire Hydrant Cap';

SELECT DISTINCT Suppliers.sname
FROM Suppliers
JOIN Catalog ON Suppliers.sid = Catalog.sid
JOIN Parts ON Catalog.pid = Parts.pid
WHERE Parts.color = 'Green';

SELECT Suppliers.sname
FROM Suppliers
WHERE sid NOT IN (
    SELECT Catalog.sid
    FROM Catalog
    JOIN Parts ON Catalog.pid = Parts.pid
    WHERE Parts.color = 'Green'
);

SELECT Suppliers.sname, COUNT(Catalog.pid)
FROM Suppliers
LEFT JOIN Catalog ON Suppliers.sid = Catalog.sid
GROUP BY Suppliers.sid, Suppliers.sname;

SELECT sname
FROM (
    SELECT Suppliers.sname, COUNT(*) AS total
    FROM Suppliers
    JOIN Catalog ON Suppliers.sid = Catalog.sid
    GROUP BY Suppliers.sid, Suppliers.sname
) AS T
WHERE total = (
    SELECT MAX(total)
    FROM (
        SELECT COUNT(*) AS total
        FROM Catalog
        GROUP BY sid
    ) AS C
);

SELECT sname
FROM (
    SELECT Suppliers.sname, COUNT(*) AS total
    FROM Suppliers
    JOIN Catalog ON Suppliers.sid = Catalog.sid
    GROUP BY Suppliers.sid, Suppliers.sname
) AS T
WHERE total > 5;