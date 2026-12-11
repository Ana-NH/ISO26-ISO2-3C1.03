# Índice de trazabilidad RF18

[Índice completo por ID y destino JUnit o manual](trazabilidad.csv). Cada ID aparece una sola vez. Las futuras invocaciones parametrizadas deberán conservar su identificador PW en el nombre JUnit y en Surefire. Si un caso dirigido tiene varias entradas declaradas, se podrán añadir sufijos de variante sin cambiar el ID raíz.

| Regla | Cantidad de referencias | Dirigidos o manuales | Matrices |
| --- | --- | --- | --- |
| RN-CU18-01 | 73 | VIS-04, CON-02, ERR-02, ASY-01, ASY-02, ASY-03, ASY-04, ASY-05, NAV-01, NAV-02, INT-01, MAN-01, MAN-12 | PW-N.csv, PW-C.csv, PW-E.csv, PW-S.csv |
| RN-CU18-02 | 90 | VIS-01, VIS-04, CON-01, CON-02, ERR-02, ASY-02, ASY-03, ASY-04, NAV-01, NAV-02, INT-01, MAN-01, MAN-02, MAN-11, MAN-12 | PW-N.csv, PW-C.csv, PW-P.csv, PW-E.csv, PW-S.csv |
| RN-CU18-03 | 36 | VIS-01, VIS-02, VIS-03, MOD-01, MOD-02, MOD-04, ROL-01, MAN-03, MAN-04, MAN-05 | PW-C.csv, PW-R.csv |
| RN-CU18-04 | 52 | VIS-02, MOD-01, MOD-03, CON-01, ROL-01, ROL-02, ERR-03, MAN-03, MAN-05, MAN-07, MAN-10 | PW-C.csv, PW-R.csv, PW-P.csv |
| RN-CU18-05 | 33 | ROL-02, MAN-11 | PW-R.csv, PW-E.csv |
| RN-CU18-06 | 40 | VIS-01, VIS-03, MOD-03, CON-01, CON-02, PER-01, PER-02, MAN-07, MAN-08, MAN-09, MAN-10 | PW-C.csv, PW-P.csv |
| RN-CU18-07 | 2 | ROL-02, ROL-03 |  |
| RN-CU18-08 | 52 | MOD-02, ROL-04, PER-01, PER-03, INT-03, MAN-06 | PW-R.csv, PW-P.csv, PW-E.csv |
| RN-CU18-09 | 77 | MOD-02, MOD-03, ROL-01, ROL-04, PER-03, PER-04, ERR-01, ERR-03, ASY-01, ASY-02, ASY-05, INT-03, MAN-05, MAN-08, MAN-09, MAN-11 | PW-R.csv, PW-P.csv, PW-E.csv, PW-S.csv |
| RN-CU18-10 | 79 | VIS-03, ROL-01, ROL-04, PER-02, PER-03, PER-04, ERR-01, ERR-02, ASY-03, ASY-04, INT-01, INT-02, INT-03, MAN-05, MAN-06, MAN-08, MAN-09, MAN-11 | PW-R.csv, PW-P.csv, PW-E.csv, PW-S.csv |
| RN-CU18-11 | 18 | ROL-01, NAV-01, INT-01, MAN-01, MAN-05, MAN-12 | PW-N.csv |
| RN-CU18-12 | 4 | PER-02, INT-02, MAN-08, MAN-09 |  |
| RN-CU18-13 | 41 | PER-04, ERR-01, ASY-01, ASY-03, INT-02, INT-03, MAN-11 | PW-E.csv, PW-S.csv |

130 casos únicos de diseño. 31 dirigidos, 87 filas parametrizadas y 12 manuales. Los testigos Each-Use y la regresión acreditada son referencias separadas.
