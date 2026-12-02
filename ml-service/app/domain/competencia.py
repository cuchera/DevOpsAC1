"""Domínio de competências (RF02 — Gabriel).

Regras puras, sem dependência de framework: definem os níveis de competência,
as features usadas pelo modelo e a regra de negócio que rotula a base sintética
de treinamento (substitui uma base histórica real, inexistente no MVP).
"""
from dataclasses import dataclass

NIVEIS = ["INICIANTE", "INTERMEDIARIO", "AVANCADO", "ESPECIALISTA"]

FEATURES = [
    "nota_tecnica",
    "nota_comportamental",
    "horas_treinamento",
    "anos_experiencia",
    "cursos_concluidos",
]


@dataclass(frozen=True)
class PerfilCompetencia:
    nota_tecnica: float          # 0..10 — avaliação técnica
    nota_comportamental: float   # 0..10 — avaliação comportamental
    horas_treinamento: float     # horas de treinamento nos últimos 12 meses
    anos_experiencia: float      # anos de experiência na função
    cursos_concluidos: int       # cursos concluídos na plataforma

    def validar(self) -> None:
        if not 0 <= self.nota_tecnica <= 10 or not 0 <= self.nota_comportamental <= 10:
            raise ValueError("As notas devem estar entre 0 e 10.")
        if self.horas_treinamento < 0 or self.anos_experiencia < 0 or self.cursos_concluidos < 0:
            raise ValueError("Horas, anos de experiência e cursos não podem ser negativos.")

    def como_vetor(self) -> list[float]:
        return [
            float(self.nota_tecnica),
            float(self.nota_comportamental),
            float(self.horas_treinamento),
            float(self.anos_experiencia),
            float(self.cursos_concluidos),
        ]

    def chave_cache(self) -> tuple:
        """Arredonda as features para aumentar a taxa de acerto do cache (RNF01)."""
        return (
            round(self.nota_tecnica, 1),
            round(self.nota_comportamental, 1),
            round(self.horas_treinamento),
            round(self.anos_experiencia, 1),
            int(self.cursos_concluidos),
        )


def pontuacao_composta(v: list[float]) -> float:
    """Índice 0..10 que combina as features com pesos definidos pela área de RH."""
    nota_tecnica, nota_comportamental, horas, anos, cursos = v
    horas_norm = min(horas / 12.0, 10.0)       # 120h/ano = 10
    anos_norm = min(anos * 1.25, 10.0)          # 8 anos = 10
    cursos_norm = min(cursos * 1.0, 10.0)       # 10 cursos = 10
    return (
        0.40 * nota_tecnica
        + 0.15 * nota_comportamental
        + 0.15 * horas_norm
        + 0.20 * anos_norm
        + 0.10 * cursos_norm
    )


def rotular(v: list[float]) -> str:
    p = pontuacao_composta(v)
    if p < 4.0:
        return "INICIANTE"
    if p < 6.0:
        return "INTERMEDIARIO"
    if p < 8.0:
        return "AVANCADO"
    return "ESPECIALISTA"
