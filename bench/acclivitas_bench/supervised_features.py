"""Small, versioned comparison features. They are signals, never gold labels."""
import re
import unicodedata
from difflib import SequenceMatcher
import numpy as np
from sklearn.base import BaseEstimator, TransformerMixin
from sklearn.pipeline import Pipeline, FeatureUnion
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.preprocessing import FunctionTransformer, StandardScaler
from sklearn.linear_model import LogisticRegression

NUMBER_WORDS = 'zero one two three four five six seven eight nine ten eleven twelve thirteen fourteen fifteen sixteen seventeen eighteen nineteen twenty thirty forty fifty sixty seventy eighty ninety hundred thousand'.split()
PRONOUNS = 'i you he she it we they me him her us them my your his its our their'.split()
TIME = 'yesterday today tomorrow ago last next now will would was were did had'.split()
NEGATIONS = 'no not never none nobody nothing neither without cannot'.split()
CONFIG = dict(version='pair-features-v1',threads=4,folds=3,seed=42,
    tfidf=dict(ngram_range=[1,2],max_features=2000,min_df=1,sublinear_tf=True,lowercase=True),
    model=dict(penalty='l2',C=1,solver='lbfgs',class_weight='balanced',max_iter=1000,tol=1e-4),
    vocabularies=dict(numbers=NUMBER_WORDS,pronouns=PRONOUNS,time=TIME,negations=NEGATIONS,negation_suffix="n't"),
    normalization='NFKC, casefold, curly apostrophe to ASCII, collapse whitespace; no contraction expansion')


def text(value):
    return ' '.join(unicodedata.normalize('NFKC',value).casefold().replace('’',"'").split())


def field_text(rows, field):
    return [' '.join(row[field]) if field=='accepted' else row[field] for row in rows]


def tokens(value):
    return set(re.findall(r"\w+",text(value)))


def similarity(a,b):
    return SequenceMatcher(None,a,b,autojunk=False).ratio()


def overlap(a,b):
    return len(a & b)/len(a | b) if a | b else 0.


class NumericFeatures(TransformerMixin, BaseEstimator):
    names=['equal','char_similarity','variant_char_similarity','token_overlap','variant_token_overlap',
           'length_ratio','word_length_ratio','numbers_differ','negation_differ','pronouns_differ','time_differ']

    def fit(self, X, y=None):
        return self

    def transform(self, X):
        rows=[]
        for row in X:
            ref,answer=text(row['reference']),text(row['answer'])
            a,b=tokens(ref),tokens(answer)
            variants=[text(v) for v in row['accepted']]
            def number_set(s):return {v for v in s if v.isdigit() or v in NUMBER_WORDS}
            def negative(value,s):return bool(s & set(NEGATIONS) or re.search(r"\w+n't\b",value))
            rows.append([float(ref==answer),similarity(ref,answer),max(similarity(v,answer) for v in variants),
                overlap(a,b),max(overlap(tokens(v),b) for v in variants),len(answer)/max(1,len(ref)),
                len(answer.split())/max(1,len(ref.split())),float(number_set(a)!=number_set(b)),
                float(negative(ref,a)!=negative(answer,b)),float((a & set(PRONOUNS))!=(b & set(PRONOUNS))),
                float((a & set(TIME))!=(b & set(TIME)))])
        return np.asarray(rows,dtype=np.float64)


def build_pipeline(config=None):
    config = config or CONFIG
    fields=[]
    for field in ['objective','reference','accepted','answer']:
        params=dict(config['tfidf']);params['ngram_range']=tuple(params['ngram_range'])
        fields.append((field,Pipeline([('extract',FunctionTransformer(field_text,kw_args={'field':field},validate=False)),
                                      ('tfidf',TfidfVectorizer(**params))])))
    fields.append(('numeric',Pipeline([('extract',NumericFeatures()),('scale',StandardScaler())])))
    return Pipeline([('features',FeatureUnion(fields)),('model',LogisticRegression(**config['model']))])
