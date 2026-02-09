/**
 * Phase F — Extensions de Cybersécurité pour le compilateur MiniJava.
 *
 * <p>Ce package regroupe l'ensemble des modules orientés sécurité qui exploitent
 * les phases existantes du compilateur (AST, sémantique, IR, génération de code)
 * pour fournir des fonctionnalités de cybersécurité.</p>
 *
 * <h2>Modules disponibles :</h2>
 * <ul>
 *   <li><b>Analyse de teinte (Taint Analysis)</b> — Suivi de la propagation
 *       des données non fiables à travers le programme pour détecter
 *       les vulnérabilités de type injection.</li>
 *   <li><b>Détection de vulnérabilités (Vulnerability Detector)</b> —
 *       Reconnaissance de motifs dangereux dans l'AST (boucles infinies,
 *       débordements d'entiers, accès tableau non vérifié, etc.).</li>
 *   <li><b>Obfuscation de code (Code Obfuscation)</b> — Transformations
 *       au niveau de la représentation intermédiaire pour rendre le code
 *       résistant à l'ingénierie inverse (aplatissement du flot de contrôle,
 *       prédicats opaques, code mort).</li>
 *   <li><b>Durcissement de sécurité (Security Hardening)</b> — Injection
 *       de protections au niveau MIPS (canaris de pile, vérification de bornes,
 *       initialisation forcée des variables).</li>
 *   <li><b>Fuzzer basé sur la grammaire (Grammar Fuzzer)</b> — Génération
 *       automatique de programmes MiniJava syntaxiquement valides pour tester
 *       la robustesse du compilateur.</li>
 *   <li><b>Moteur de règles de sécurité (Security Rule Engine)</b> —
 *       Mini-DSL permettant de définir et d'appliquer des règles de sécurité
 *       personnalisées sur l'AST.</li>
 * </ul>
 *
 * @author Extension Cybersécurité
 */
package phase.f_security;
