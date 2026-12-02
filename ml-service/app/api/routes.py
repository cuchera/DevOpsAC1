"""Adapter de entrada síncrono (REST) — classificação de competências (RF02/RNF01 — Gabriel)."""
from fastapi import APIRouter, HTTPException, Request, Response
from pydantic import BaseModel, Field

from app.domain.competencia import PerfilCompetencia

router = APIRouter(prefix="/api/v1")


class ClassificacaoRequest(BaseModel):
    colaboradorId: int | None = None
    notaTecnica: float = Field(ge=0, le=10)
    notaComportamental: float = Field(ge=0, le=10)
    horasTreinamento: float = Field(ge=0, le=2000)
    anosExperiencia: float = Field(ge=0, le=60)
    cursosConcluidos: int = Field(ge=0, le=500)


@router.post("/classificacoes")
def classificar(body: ClassificacaoRequest, request: Request, response: Response) -> dict:
    classificador = request.app.state.classificador
    perfil = PerfilCompetencia(
        nota_tecnica=body.notaTecnica,
        nota_comportamental=body.notaComportamental,
        horas_treinamento=body.horasTreinamento,
        anos_experiencia=body.anosExperiencia,
        cursos_concluidos=body.cursosConcluidos,
    )
    try:
        resultado = classificador.classificar(perfil)
    except ValueError as erro:
        raise HTTPException(status_code=422, detail=str(erro)) from erro
    response.headers["X-Tempo-Processamento-Ms"] = str(resultado["tempoProcessamentoMs"])
    return {"colaboradorId": body.colaboradorId, **resultado}


@router.get("/modelo")
def modelo_ativo(request: Request) -> dict:
    registry = request.app.state.registry
    classificador = request.app.state.classificador
    modelo = registry.ativo()
    total = classificador.cache.acertos + classificador.cache.falhas
    return {
        "versao": modelo.versao,
        "algoritmo": modelo.algoritmo,
        "acuracia": modelo.acuracia,
        "treinadoEm": modelo.treinado_em,
        "cache": {
            "acertos": classificador.cache.acertos,
            "falhas": classificador.cache.falhas,
            "taxaAcerto": round(classificador.cache.acertos / total, 4) if total else 0.0,
        },
    }
